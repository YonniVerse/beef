<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Models\Goal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Outings\Models\Outing;
use App\Domain\Photos\Models\Photo;
use App\Domain\Places\Models\Place;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Database\QueryException;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->theirs = mealOf(crewOf($this->stranger), [$this->stranger]);
    Sanctum::actingAs($this->user);
});

function pull(?string $cursor = null): TestResponse
{
    return test()->getJson('/api/v1/sync'.($cursor === null ? '' : '?cursor='.urlencode($cursor)))->assertOk();
}

/** @return list<TestResponse> toutes les pages d'un passage */
function pullAll(?string $cursor = null): array
{
    $pages = [];

    do {
        $pages[] = $page = pull($cursor);
        $cursor = $page->json('nextCursor');
    } while ($page->json('hasMore'));

    return $pages;
}

it('gives everything by pages without a cursor, then nothing but the crew', function (): void {
    $pages = pullAll();
    $places = array_merge(...array_map(fn (TestResponse $page): array => $page->json('places.*.id'), $pages));

    assertMatchesContract($pages[0], 'get', '/sync');
    expect(array_unique($places))->toHaveCount(113)
        ->and($pages[0]->json('reset'))->toBeFalse()
        ->and($pages[0]->json('crew.id'))->toBe($this->crew->id)
        ->and($pages[0]->json('meals.*.id'))->toBe([$this->meal->id]);

    pull(end($pages)->json('nextCursor'))->assertJsonPath('places', [])->assertJsonPath('meals', [])
        ->assertJsonPath('crew.id', $this->crew->id);
});

it('synchronizes place information and photo fields', function (): void {
    $place = Place::firstOrFail();
    $place->update(['phone' => '0340000000', 'opening_hours' => '08:00-18:00', 'is_closed' => true]);

    $response = pull();
    $synced = collect($response->json('places'))->firstWhere('id', $place->id);

    assertMatchesContract($response, 'get', '/sync');
    expect($synced)->toMatchArray([
        'phone' => '0340000000', 'openingHours' => '08:00-18:00', 'isClosed' => true,
        'photoUrl' => null, 'photoThumbnailUrl' => null, 'photoCredit' => null,
    ]);
});

it('sends again a meal revealed by the deadline, without any write', function (): void {
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->user->id]);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->travel(48)->hours();

    pull($cursor)->assertJsonPath('meals.0.id', $this->meal->id)->assertJsonPath('meals.0.isRevealed', true);
});

it('never loses a write still in progress during a read', function (): void {
    config(['database.connections.writer' => config('database.connections.pgsql')]);
    $cursor = collect(pullAll())->last()->json('nextCursor');
    $writer = DB::connection('writer');
    $writer->beginTransaction();
    $writer->table('places')->where('id', Place::firstOrFail()->id)->update(['name' => 'Renommé']);

    $during = pull($cursor)->assertJsonPath('places', []);
    $writer->commit();

    pull($during->json('nextCursor'))->assertJsonPath('places.0.name', 'Renommé');
    $writer->disconnect();
});

it('reveals older ratings as soon as I rate', function (): void {
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->mate->id, 'comment' => 'secret']);
    $item = eat($this->meal, [$this->user]);
    $pages = pullAll();
    expect($pages[0]->json('meals.0.ratings'))->toBe([]);

    $this->putJson("/api/v1/meals/{$this->meal->id}/rating", onSiteScores(4, $item))->assertOk();

    expect(pull(end($pages)->json('nextCursor'))->json('meals.0.ratings.*.comment'))->toContain('secret');
});

it('keeps the others ratings secret after the deadline', function (): void {
    Rating::factory()->create(['meal_id' => $this->meal->id, 'user_id' => $this->mate->id, 'comment' => 'secret']);
    $this->travel(48)->hours();

    expect(pull()->getContent())->not->toContain('secret');
});

it('tells the phone to start over after leaving or changing crew', function (bool $joinsAnother): void {
    $cursor = collect(pullAll())->last()->json('nextCursor');
    CrewMember::where('user_id', $this->user->id)->delete();
    $next = $joinsAnother ? crewOf($this->user, User::factory()->create()) : null;

    $response = pull($cursor)->assertJsonPath('reset', true)->assertJsonPath('crew.id', $next?->id)
        ->assertJsonPath('meals', []);

    assertMatchesContract($response, 'get', '/sync');
    expect($response->json('places'))->not->toBeEmpty();
})->with([false, true]);

it('sends photos and then their deletion', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $cursor = collect(pullAll())->last()->json('nextCursor');
    $photo = Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);
    $added = pull($cursor)->assertJsonPath('meals.0.photos.0.id', $photo->id);
    expect($added->json('meals.0.photos.0.thumbnailUrl'))->toContain('/image/authenticated/s--');

    $this->deleteJson("/api/v1/photos/{$photo->id}")->assertNoContent();

    $response = pull($added->json('nextCursor'))->assertJsonPath('deletions.photoIds', [$photo->id])
        ->assertJsonPath('meals.0.photos', []);
    assertMatchesContract($response, 'get', '/sync');
});

it('refuses a cursor it did not give', function (Closure $cursor): void {
    $value = $cursor->call($this);
    Sanctum::actingAs($this->user);

    $response = $this->getJson('/api/v1/sync?'.http_build_query(['cursor' => $value]))
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_cursor');

    assertMatchesContract($response, 'get', '/sync');
})->with([
    'garbage' => [fn (): string => 'abc'],
    'array' => [fn (): array => ['a']],
    'another account cursor' => [function (): string {
        Sanctum::actingAs($this->mate);

        return pull()->json('nextCursor');
    }],
]);

it('needs a token', function (): void {
    app('auth')->forgetGuards();

    assertMatchesContract($this->getJson('/api/v1/sync')->assertUnauthorized(), 'get', '/sync');
});

it('sends a change of the card', function (): void {
    $cursor = collect(pullAll())->last()->json('nextCursor');
    $item = MenuItem::factory()->create(['name' => 'Reine']);
    $added = pull($cursor)->assertJsonPath('menuItems.0.id', $item->id);

    $this->patchJson("/api/v1/menu-items/{$item->id}", ['isRetired' => true])->assertOk();

    $response = pull($added->json('nextCursor'))->assertJsonPath('menuItems.0.isRetired', true)
        ->assertJsonPath('places', []);
    assertMatchesContract($response, 'get', '/sync');
});

it('pages through a long card', function (): void {
    MenuItem::factory()->count(101)->sequence(fn ($sequence): array => ['name' => "Plat {$sequence->index}"])->create();

    $ids = array_merge(...array_map(fn (TestResponse $page): array => $page->json('menuItems.*.id'), pullAll()));

    expect(array_unique($ids))->toHaveCount(101);
});

it('sends again a meal whose tastes changed', function (): void {
    $item = eat($this->meal, [$this->user]);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->meal->eatings()->where('menu_item_id', $item->id)->update(['taste' => 3]);

    pull($cursor)->assertJsonPath('meals.0.id', $this->meal->id);
});

it('sends an outing, its answers, its meal and its cancellation', function (): void {
    $crew = ['crew_id' => $this->crew->id, 'author_id' => $this->user->id];
    $first = pullAll();
    [$outing, $closed] = Outing::factory()->count(2)->create($crew)->all();
    Outing::factory()->create(['crew_id' => $this->theirs->crew_id, 'author_id' => $this->stranger->id]);
    $added = pull(end($first)->json('nextCursor'))->assertJsonPath('outings.*.id', [$outing->id, $closed->id]);

    $this->putJson("/api/v1/outings/{$outing->id}/answer", ['answer' => 'present'])->assertOk();
    $this->putJson("/api/v1/outings/{$closed->id}/meal", ['mealId' => $this->meal->id])->assertOk();
    $answered = pull($added->json('nextCursor'))->assertJsonPath('outings.0.answers.0.answer', 'present')
        ->assertJsonPath('outings.1.mealId', $this->meal->id);
    assertMatchesContract($answered, 'get', '/sync');

    $this->deleteJson("/api/v1/outings/{$outing->id}")->assertNoContent();
    $cancelled = pull($answered->json('nextCursor'))->assertJsonPath('outings', [])
        ->assertJsonPath('deletions.outingIds', [$outing->id]);
    assertMatchesContract($cancelled, 'get', '/sync');
    // Un téléphone vide n'a rien à effacer.
    pull()->assertJsonPath('outings.*.id', [$closed->id])->assertJsonPath('deletions.outingIds', []);
});

it('announces the cancellation of a future outing to the other member', function (): void {
    $outing = Outing::factory()->create([
        'crew_id' => $this->crew->id, 'author_id' => $this->user->id, 'planned_at' => now()->addWeek(),
    ]);
    Sanctum::actingAs($this->mate);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    Sanctum::actingAs($this->user);
    $this->deleteJson("/api/v1/outings/{$outing->id}")->assertNoContent();

    Sanctum::actingAs($this->mate);
    pull($cursor)->assertJsonPath('outings', [])
        ->assertJsonPath('deletions.outingIds', [$outing->id]);
    expect($this->meal->fresh())->not->toBeNull();
});

it('sends an outing again when a member who answered leaves', function (): void {
    $outing = Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id]);
    $outing->answers()->create(['user_id' => $this->mate->id, 'answer' => 'present']);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    Sanctum::actingAs($this->mate);
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();
    Sanctum::actingAs($this->user);

    pull($cursor)->assertJsonPath('outings.0.id', $outing->id)->assertJsonPath('outings.0.answers', []);
});

it('pages through many outings', function (): void {
    Outing::factory()->count(51)->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id]);

    $ids = array_merge(...array_map(fn (TestResponse $page): array => $page->json('outings.*.id'), pullAll()));

    expect(array_unique($ids))->toHaveCount(51);
});

it('gives all active goals of the crew every time', function (): void {
    $goals = Goal::factory()->count(2)->create(['crew_id' => $this->crew->id]);
    Goal::factory()->create(['crew_id' => $this->theirs->crew_id]);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $unchanged = pull($cursor)->assertJsonPath('goals.*.id', $goals->pluck('id')->all());
    assertMatchesContract($unchanged, 'get', '/sync');
    $this->deleteJson("/api/v1/goals/{$goals[0]->id}")->assertNoContent();

    pull($unchanged->json('nextCursor'))->assertJsonPath('goals.*.id', [$goals[1]->id]);
    CrewMember::where('user_id', $this->user->id)->delete();
    pull($cursor)->assertJsonPath('reset', true)->assertJsonPath('goals', [])->assertJsonPath('outings', []);
});

it('sends my notifications of this crew, then their reading', function (): void {
    $mine = Notification::factory()->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id]);
    Notification::factory()->create(['user_id' => $this->mate->id, 'crew_id' => $this->crew->id]);
    Notification::factory()->create(['user_id' => $this->user->id, 'crew_id' => $this->theirs->crew_id]);
    Notification::factory()->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id, 'occurred_at' => now()->subDays(91)]);

    $first = pull()->assertJsonPath('notifications.*.id', [$mine->id])->assertJsonPath('notifications.0.isRead', false);
    assertMatchesContract($first, 'get', '/sync');
    $cursor = collect(pullAll())->last()->json('nextCursor');
    $this->putJson("/api/v1/notifications/{$mine->id}/read")->assertNoContent();

    pull($cursor)->assertJsonPath('notifications.*.id', [$mine->id])->assertJsonPath('notifications.0.isRead', true);
});

it('pages through many notifications', function (): void {
    Notification::factory()->count(101)->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id]);

    $ids = array_merge(...array_map(fn (TestResponse $page): array => $page->json('notifications.*.id'), pullAll()));

    expect(array_unique($ids))->toHaveCount(101);
});

it('sends the meals again when a participant changes name', function (): void {
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->patchJson('/api/v1/profile', ['name' => 'Autre'])->assertOk();

    pull($cursor)->assertJsonPath('meals.*.id', [$this->meal->id])->assertJsonPath('meals.0.participants.0.name', 'Autre');
});

it('sends every favorite each time, so that a removed one disappears', function (): void {
    [$first, $second] = Place::orderBy('id')->limit(2)->get()->all();
    $this->putJson("/api/v1/places/{$first->id}/favorite")->assertNoContent();
    $this->putJson("/api/v1/places/{$second->id}/favorite")->assertNoContent();
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->deleteJson("/api/v1/places/{$first->id}/favorite")->assertNoContent();
    $response = pull($cursor)->assertJsonPath('favorites', [['userId' => $this->user->id, 'placeIds' => [$second->id]]])
        ->assertJsonPath('places', []);
    assertMatchesContract($response, 'get', '/sync');
});

it('sends a meal again when its wait is corrected', function (): void {
    $this->meal->update(['mode' => 'takeaway']);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->patchJson("/api/v1/meals/{$this->meal->id}", ['waitMinutes' => 25])->assertOk();
    pull($cursor)->assertJsonPath('meals.*.id', [$this->meal->id])->assertJsonPath('meals.0.waitMinutes', 25);
});

it('sends a meal again when its shares or its participants change', function (): void {
    $item = MenuItem::factory()->create();
    $watcher = User::factory()->create();
    CrewMember::factory()->for($this->crew)->for($watcher)->create();
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->putJson("/api/v1/meals/{$this->meal->id}/dishes", ['dishes' => dishesSent($item)])->assertOk();
    $filled = pull($cursor)->assertJsonPath('meals.*.id', [$this->meal->id]);
    expect(collect($filled->json('meals.0.participants'))->firstWhere('id', $this->user->id)['dishes'])->toHaveCount(1);
    assertMatchesContract($filled, 'get', '/sync');

    Sanctum::actingAs($watcher);
    $this->putJson("/api/v1/meals/{$this->meal->id}/participation")->assertOk();
    Sanctum::actingAs($this->user);
    $joined = pull($filled->json('nextCursor'))->assertJsonCount(3, 'meals.0.participants');

    Sanctum::actingAs($watcher);
    $this->deleteJson("/api/v1/meals/{$this->meal->id}/participation")->assertOk();
    Sanctum::actingAs($this->user);
    pull($joined->json('nextCursor'))->assertJsonCount(2, 'meals.0.participants');
});

it('sends the deletion of a meal, of its photos and the reopening of its outing', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $photo = Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);
    $outing = Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id, 'meal_id' => $this->meal->id]);
    $cursor = collect(pullAll())->last()->json('nextCursor');

    $this->deleteJson("/api/v1/meals/{$this->meal->id}")->assertNoContent();

    Sanctum::actingAs($this->mate);
    $mine = collect(pullAll())->last();
    // Un téléphone vide n'a rien à effacer.
    $mine->assertJsonPath('deletions.mealIds', [])->assertJsonPath('meals', []);

    Sanctum::actingAs($this->user);
    $response = pull($cursor)->assertJsonPath('deletions.mealIds', [$this->meal->id])
        ->assertJsonPath('deletions.photoIds', [$photo->id])->assertJsonPath('meals', [])
        ->assertJsonPath('outings.0.id', $outing->id)->assertJsonPath('outings.0.mealId', null);
    assertMatchesContract($response, 'get', '/sync');
    pull($response->json('nextCursor'))->assertJsonPath('deletions.mealIds', []);
});

it('never tells another crew about a deleted meal', function (): void {
    Sanctum::actingAs($this->stranger);
    $cursor = collect(pullAll())->last()->json('nextCursor');
    Sanctum::actingAs($this->user);
    $this->deleteJson("/api/v1/meals/{$this->meal->id}")->assertNoContent();

    Sanctum::actingAs($this->stranger);
    pull($cursor)->assertJsonPath('deletions.mealIds', []);
});

it('makes simultaneous writes on the meals of a crew wait for each other', function (string $method, string $path): void {
    config(['database.connections.writer' => config('database.connections.pgsql')]);
    $item = MenuItem::factory()->create();
    $other = DB::connection('writer');
    $other->beginTransaction();
    $other->table('crews')->where('id', $this->crew->id)->lockForUpdate()->get();
    DB::statement("set lock_timeout = '100ms'");
    $input = [...openingOf($item, [$this->user, $this->mate]), 'dishes' => dishesSent($item)];
    $send = fn (): TestResponse => $this->json($method, '/api/v1/meals'.str_replace('{meal}', $this->meal->id, $path), $input);

    // Bloquée tant que l'autre écriture n'a pas fini, donc jamais décidée sur un état dépassé.
    $this->withoutExceptionHandling();
    expect($send)->toThrow(QueryException::class, 'lock timeout');
    $other->rollBack();
    expect($send()->isSuccessful())->toBeTrue();
    $other->disconnect();
})->with([['POST', ''], ['PUT', '/{meal}/dishes'], ['PUT', '/{meal}/participation'], ['DELETE', '/{meal}']]);

it('makes one meal of two openings sent by two phones', function (): void {
    $item = MenuItem::factory()->create(['place_id' => Place::whereNot('type', 'spot')->orderByDesc('id')->firstOrFail()->id]);
    $cursor = collect(pullAll())->last()->json('nextCursor');
    [$first, $second] = [openingOf($item, [$this->user, $this->mate]), openingOf($item, [$this->mate, $this->user])];
    $this->postJson('/api/v1/meals', $first)->assertCreated();
    Sanctum::actingAs($this->mate);
    $this->postJson('/api/v1/meals', $second)->assertOk();

    Sanctum::actingAs($this->user);
    pull($cursor)->assertJsonPath('meals.*.id', [$first['id']])->assertJsonPath('deletions.mealIds', []);
});
