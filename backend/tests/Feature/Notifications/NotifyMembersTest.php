<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Models\Goal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Models\Place;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    [$this->user, $this->mate, $this->watcher, $this->stranger] = User::factory()->count(4)->create()->sortBy('id')->values()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->watcher);
    crewOf($this->stranger);
    Sanctum::actingAs($this->user);
});

/** @return array<string, mixed> repas de deux personnes, au même plat */
function mealInput(MenuItem $item, User ...$eaters): array
{
    $ids = array_map(fn (User $user): string => $user->id, $eaters);

    return [
        'id' => (string) Str::uuid7(), 'placeId' => $item->place_id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'on_site', 'proofType' => 'position', 'participantIds' => $ids,
        'dishes' => [['menuItemId' => $item->id, 'eaterIds' => $ids]],
    ];
}

/** @return array<string, int|string> */
function provenUpload(string $mealId, User $author): array
{
    $publicId = "beef/meals/$mealId/{$author->id}/".Str::random(32);

    return ['publicId' => $publicId, 'version' => 17, 'format' => 'jpg', 'signature' => sha1("public_id=$publicId&version=17secret")];
}

it('asks the other participants to rate a new meal, once', function (): void {
    $input = mealInput(MenuItem::factory()->create(), $this->user, $this->mate);

    $this->postJson('/api/v1/meals', $input)->assertCreated();
    $this->postJson('/api/v1/meals', $input)->assertOk();

    expect(notified())->toBe(['meal_to_rate' => [$this->mate->id]])
        ->and(Notification::sole()->subject_id)->toBe($input['id'])
        ->and(Notification::sole()->actor_id)->toBe($this->user->id);
});

it('tells the participants when the last rating reveals the others', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->putJson("/api/v1/meals/{$meal->id}/rating", onSiteScores())->assertOk();
    expect(notified())->toBe([]);

    Sanctum::actingAs($this->mate);
    $this->putJson("/api/v1/meals/{$meal->id}/rating", onSiteScores())->assertOk();
    $this->putJson("/api/v1/meals/{$meal->id}/rating", onSiteScores())->assertOk();

    expect(notified())->toBe(['ratings_revealed' => [$this->user->id]]);
});

it('says nothing about a rating given after the deadline', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    Rating::factory()->create(['meal_id' => $meal->id, 'user_id' => $this->mate->id]);
    $this->travel(48)->hours();

    $this->putJson("/api/v1/meals/{$meal->id}/rating", onSiteScores())->assertOk();

    expect(notified())->toBe([]);
});

it('tells the crew about a planned, changed and cancelled outing', function (): void {
    $others = [$this->mate->id, $this->watcher->id];
    $input = ['id' => (string) Str::uuid7(), 'plannedAt' => now()->addDay()->toIso8601String()];
    $url = "/api/v1/outings/{$input['id']}";
    $this->postJson('/api/v1/outings', $input)->assertCreated();
    $this->postJson('/api/v1/outings', $input)->assertOk();
    expect(notified())->toBe(['outing_proposed' => $others]);

    $this->patchJson($url, ['plannedAt' => $input['plannedAt']])->assertOk();
    expect(notified())->not->toHaveKey('outing_changed');
    $this->patchJson($url, ['placeId' => Place::firstOrFail()->id])->assertOk();
    $this->deleteJson($url)->assertNoContent();
    $this->deleteJson($url)->assertNoContent();

    expect(notified())->toEqualCanonicalizing([
        'outing_proposed' => $others, 'outing_changed' => $others, 'outing_cancelled' => $others,
    ]);
});

it('tells everyone, the author too, when a meal achieves a goal', function (): void {
    $goal = Goal::factory()->create(['crew_id' => $this->crew->id, 'target' => 1]);
    Goal::factory()->create(['crew_id' => $this->crew->id, 'target' => 5]);
    $item = MenuItem::factory()->create();

    $this->postJson('/api/v1/meals', mealInput($item, $this->user, $this->mate))->assertCreated();
    $this->postJson('/api/v1/meals', mealInput($item, $this->user, $this->mate))->assertCreated();

    expect(notified()['goal_achieved'])->toBe([$this->user->id, $this->mate->id, $this->watcher->id])
        ->and(Notification::where('type', 'goal_achieved')->pluck('subject_id')->unique()->all())->toBe([$goal->id]);
});

it('announces a new member once', function (): void {
    CrewMember::where('user_id', $this->stranger->id)->delete();
    Sanctum::actingAs($this->stranger);

    $this->postJson('/api/v1/crews/join', ['code' => $this->crew->invite_code])->assertOk();
    $this->postJson('/api/v1/crews/join', ['code' => $this->crew->invite_code])->assertOk();

    expect(notified())->toBe(['member_joined' => [$this->user->id, $this->mate->id, $this->watcher->id]]);
});

it('groups the unread photos of a meal', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    $url = "/api/v1/meals/{$meal->id}/photos";
    $this->postJson($url, provenUpload($meal->id, $this->user))->assertCreated();
    $this->postJson($url, provenUpload($meal->id, $this->user))->assertCreated();
    expect(notified())->toBe(['photos_added' => [$this->mate->id, $this->watcher->id]])
        ->and(Notification::pluck('actor_id')->unique()->all())->toBe([$this->user->id]);

    Sanctum::actingAs($this->mate);
    $this->postJson($url, provenUpload($meal->id, $this->mate))->assertCreated();

    // Plusieurs auteurs : plus aucun nom à afficher.
    expect(Notification::where('user_id', $this->watcher->id)->sole()->actor_id)->toBeNull();

    Notification::where('user_id', $this->watcher->id)->update(['read_at' => now()]);
    $this->postJson($url, provenUpload($meal->id, $this->mate))->assertCreated();
    expect(Notification::where('user_id', $this->watcher->id)->count())->toBe(2);
});

it('writes nothing for a muted topic', function (): void {
    Sanctum::actingAs($this->mate);
    $this->putJson('/api/v1/profile/notifications', ['topic' => 'outings', 'isEnabled' => false])->assertOk();
    Sanctum::actingAs($this->user);

    $this->postJson('/api/v1/outings', ['id' => (string) Str::uuid7(), 'plannedAt' => now()->addDay()->toIso8601String()])->assertCreated();

    expect(notified())->toBe(['outing_proposed' => [$this->watcher->id]]);
});

it('writes nothing when the event is refused', function (): void {
    Outing::factory()->count(50)->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id]);

    $this->postJson('/api/v1/outings', ['id' => (string) Str::uuid7(), 'plannedAt' => now()->addDay()->toIso8601String()])->assertConflict();

    expect(notified())->toBe([]);
});
