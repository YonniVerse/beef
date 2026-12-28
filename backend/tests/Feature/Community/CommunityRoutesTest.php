<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

function communityPlaceInput(string $name = 'Chez Lala', float $latitude = -12.5, float $longitude = 49.5): array
{
    return [
        'id' => (string) Str::uuid7(), 'name' => $name, 'type' => 'restaurant',
        'latitude' => $latitude, 'longitude' => $longitude,
    ];
}

function communityItemInput(string $name = 'Mine sao'): array
{
    return ['id' => (string) Str::uuid7(), 'name' => $name, 'category' => 'main', 'sizes' => [['label' => null, 'price' => 10000]]];
}

it('marks member contributions and never exposes their author or crew', function (): void {
    $author = User::factory()->create(['name' => 'Auteur Secret 42']);
    $crew = crewOf($author);
    Sanctum::actingAs($author);

    $placeResponse = $this->postJson('/api/v1/places', communityPlaceInput())->assertCreated()
        ->assertJsonPath('data.isFromCommunity', true)
        ->assertJsonPath('data.isVerified', false)
        ->assertJsonPath('data.isHidden', false)
        ->assertJsonPath('data.isPending', false);
    $placeId = $placeResponse->json('data.id');

    $itemResponse = $this->postJson("/api/v1/places/$placeId/menu-items", ['items' => [communityItemInput()]])
        ->assertCreated()
        ->assertJsonPath('data.0.isFromCommunity', true)
        ->assertJsonPath('data.0.priceChangedAt', null);

    expect($placeResponse->getContent().$itemResponse->getContent())->not->toContain($author->id)
        ->and($placeResponse->getContent().$itemResponse->getContent())->not->toContain($crew->id);

    $list = $this->getJson('/api/v1/places')->assertOk();
    $sync = $this->getJson('/api/v1/sync')->assertOk();
    $public = $list->getContent().json_encode($sync->json('places')).json_encode($sync->json('menuItems'));
    expect($public)->not->toContain($author->id)->not->toContain($author->name)->not->toContain($crew->id)
        ->and($list->json('data.0'))->not->toHaveKeys(['authorId', 'author_id', 'crewId', 'crew_id']);

    $imported = Place::whereNull('author_id')->firstOrFail();
    expect($imported->is_from_community)->toBeFalse();
});

it('tells only the author that a place is theirs, wherever a place is returned', function (): void {
    $author = User::factory()->create();
    $crewmate = User::factory()->create();
    crewOf($author, $crewmate);
    Sanctum::actingAs($author);
    $input = communityPlaceInput();
    $url = "/api/v1/places/{$input['id']}";

    $created = $this->postJson('/api/v1/places', $input)->assertCreated()->assertJsonPath('data.isMine', true);
    assertMatchesContract($created, 'post', '/places');
    $this->postJson('/api/v1/places', $input)->assertJsonPath('data.isMine', true);
    $this->patchJson($url, ['name' => 'Chez Lala bis'])->assertOk()->assertJsonPath('data.isMine', true);

    $ownIds = fn (string $route, string $key): array => collect($this->getJson($route)->assertOk()->json($key))
        ->where('isMine', true)->pluck('id')->all();
    expect($ownIds('/api/v1/places', 'data'))->toBe([$input['id']])
        ->and($ownIds('/api/v1/sync', 'places'))->toBe([$input['id']]);

    Sanctum::actingAs($crewmate);
    $sync = $this->getJson('/api/v1/sync')->assertOk();
    assertMatchesContract($sync, 'get', '/sync');
    expect($sync->json('places.*.isMine'))->not->toBeEmpty()->each->toBeFalse()
        ->and($ownIds('/api/v1/places', 'data'))->toBe([])
        ->and($sync->json('places.*.id'))->toContain($input['id'])
        ->and(json_encode($sync->json('places')))->not->toContain($author->id);
});

it('lets only the author correct a non-verified place', function (): void {
    $author = User::factory()->create();
    $other = User::factory()->create();
    crewOf($author);
    crewOf($other);
    Sanctum::actingAs($author);
    $place = communityPlaceInput();
    $this->postJson('/api/v1/places', $place)->assertCreated();

    Sanctum::actingAs($other);
    $response = $this->patchJson("/api/v1/places/{$place['id']}", ['name' => 'Autre nom'])
        ->assertForbidden()
        ->assertJsonPath('code', 'not_place_author')
        ->assertJsonPath('message', __('errors.not_place_author'));
    assertMatchesContract($response, 'patch', '/places/{place}');
    expect(Place::findOrFail($place['id'])->name)->toBe('Chez Lala');

    $imported = Place::whereNull('author_id')->firstOrFail();
    $this->patchJson("/api/v1/places/{$imported->id}", ['name' => 'Autre nom'])
        ->assertForbidden()->assertJsonPath('code', 'not_place_author');

    Sanctum::actingAs($author);
    $this->patchJson("/api/v1/places/{$place['id']}", ['name' => 'Chez Lala bis'])->assertOk()
        ->assertJsonPath('data.name', 'Chez Lala bis');
});

it('locks a verified place while keeping dishes and prices editable', function (): void {
    $author = User::factory()->create();
    crewOf($author);
    Sanctum::actingAs($author);
    $place = communityPlaceInput();
    $this->postJson('/api/v1/places', $place)->assertCreated();
    $itemId = $this->postJson("/api/v1/places/{$place['id']}/menu-items", ['items' => [communityItemInput()]])
        ->assertCreated()->json('data.0.id');
    Place::whereKey($place['id'])->update(['is_verified' => true]);

    $response = $this->patchJson("/api/v1/places/{$place['id']}", ['name' => 'Interdit'])
        ->assertConflict()
        ->assertJsonPath('code', 'place_verified')
        ->assertJsonPath('message', __('errors.place_verified'));
    assertMatchesContract($response, 'patch', '/places/{place}');

    $this->patchJson("/api/v1/menu-items/$itemId", ['note' => 'Sans allergies'])
        ->assertOk()->assertJsonPath('data.priceChangedAt', null);

    $response = $this->patchJson("/api/v1/menu-items/$itemId", ['sizes' => [['label' => null, 'price' => 12000]]])
        ->assertOk()->assertJsonPath('data.sizes.0.price', 12000);
    assertMatchesContract($response, 'patch', '/menu-items/{menuItem}');
    expect(MenuItem::findOrFail($itemId)->price_changed_at)->not->toBeNull();
});

it('keeps a pending place inside its author crew and invisible to another crew', function (): void {
    $author = User::factory()->create();
    $mate = User::factory()->create();
    $stranger = User::factory()->create();
    crewOf($author, $mate);
    crewOf($stranger);
    Sanctum::actingAs($author);

    for ($index = 0; $index < 5; $index++) {
        $this->postJson('/api/v1/places', communityPlaceInput("Lieu $index", -12.5 + $index * 0.001, 49.5))
            ->assertCreated()->assertJsonPath('data.isPending', false);
    }

    $pending = communityPlaceInput('Lieu en attente', -12.51, 49.51);
    $this->postJson('/api/v1/places', $pending)->assertCreated()
        ->assertJsonPath('data.isPending', true);
    $item = communityItemInput('Plat en attente');
    $this->postJson("/api/v1/places/{$pending['id']}/menu-items", ['items' => [$item]])->assertCreated();

    Sanctum::actingAs($mate);
    $this->getJson('/api/v1/places')->assertOk()
        ->assertJsonFragment(['id' => $pending['id']]);
    $mateSync = $this->getJson('/api/v1/sync')->assertOk();
    expect($mateSync->json('places.*.id'))->toContain($pending['id'])
        ->and($mateSync->json('menuItems.*.id'))->toContain($item['id']);

    Sanctum::actingAs($stranger);
    $list = $this->getJson('/api/v1/places')->assertOk();
    expect($list->json('data.*.id'))->not->toContain($pending['id']);
    $sync = $this->getJson('/api/v1/sync')->assertOk();
    expect($sync->json('places.*.id'))->not->toContain($pending['id'])
        ->and($sync->json('menuItems.*.id'))->not->toContain($item['id']);

    $this->patchJson("/api/v1/places/{$pending['id']}", ['name' => 'Fuite'])
        ->assertNotFound()->assertJsonPath('code', 'place_not_found');
    $this->putJson("/api/v1/places/{$pending['id']}/favorite")->assertNotFound();
    $this->postJson("/api/v1/places/{$pending['id']}/menu-items", ['items' => [communityItemInput('Autre')]])
        ->assertNotFound();
    $this->patchJson("/api/v1/menu-items/{$item['id']}", ['note' => 'Fuite'])->assertNotFound();
    $this->postJson('/api/v1/places', $pending)->assertNotFound()->assertJsonPath('code', 'place_not_found');

    $this->postJson('/api/v1/places', [...communityPlaceInput('Lieu en attente', -12.51, 49.51), 'id' => (string) Str::uuid7()])
        ->assertCreated()->assertJsonPath('data.isPending', false);
});

it('accepts places beyond the limit as pending and never refuses the queue', function (bool $isOlderAccount, int $limit): void {
    $author = User::factory()->create();
    if ($isOlderAccount) {
        $author->forceFill(['created_at' => now()->subDays(31)])->save();
    }
    crewOf($author);
    Sanctum::actingAs($author);

    for ($index = 0; $index < $limit - 1; $index++) {
        Place::factory()->create([
            'author_id' => $author->id,
            'name' => "Ancien $index",
            'latitude' => -12.5 + $index * 0.001,
            'longitude' => 49.5,
        ]);
    }

    $this->postJson('/api/v1/places', communityPlaceInput('Dernier accepté', -12.4, 49.5))
        ->assertCreated()->assertJsonPath('data.isPending', false);
    $this->postJson('/api/v1/places', communityPlaceInput('Au-delà', -12.41, 49.5))
        ->assertCreated()->assertJsonPath('data.isPending', true);
})->with([
    'new account' => [false, 5],
    'known account' => [true, 20],
]);

it('does not count places older than a day and sends blocked accounts to pending', function (): void {
    $author = User::factory()->create();
    crewOf($author);
    Sanctum::actingAs($author);

    for ($index = 0; $index < 5; $index++) {
        $old = Place::factory()->create([
            'author_id' => $author->id,
            'name' => "Vieux $index",
            'latitude' => -12.5 + $index * 0.001,
            'longitude' => 49.5,
        ]);
        $old->forceFill(['created_at' => now()->subHours(25)])->save();
    }

    $this->postJson('/api/v1/places', communityPlaceInput('Après 24 heures', -12.4, 49.5))
        ->assertCreated()->assertJsonPath('data.isPending', false);

    $author->update(['is_adding_blocked' => true]);
    $this->postJson('/api/v1/places', communityPlaceInput('Compte bloqué', -12.41, 49.5))
        ->assertCreated()->assertJsonPath('data.isPending', true);
});

it('sends a hidden place to sync and accepts duplicates and offline meals there', function (): void {
    $author = User::factory()->create();
    $mate = User::factory()->create();
    crewOf($author, $mate);
    Sanctum::actingAs($author);
    $place = communityPlaceInput();
    $this->postJson('/api/v1/places', $place)->assertCreated();
    $itemId = $this->postJson("/api/v1/places/{$place['id']}/menu-items", ['items' => [communityItemInput()]])
        ->assertCreated()->json('data.0.id');
    Place::whereKey($place['id'])->update(['is_hidden' => true]);

    $list = $this->getJson('/api/v1/places')->assertOk();
    expect($list->json('data.*.id'))->not->toContain($place['id']);

    $sync = $this->getJson('/api/v1/sync')->assertOk();
    $hidden = collect($sync->json('places'))->firstWhere('id', $place['id']);
    expect($hidden['isHidden'] ?? null)->toBeTrue()
        ->and($sync->json('menuItems.*.id'))->toContain($itemId);

    $this->postJson('/api/v1/places', [
        ...communityPlaceInput('Chez Lala', -12.5, 49.5), 'id' => (string) Str::uuid7(),
    ])->assertCreated();

    $item = MenuItem::findOrFail($itemId);
    $meal = openingOf($item, [$author, $mate]);
    $response = $this->postJson('/api/v1/meals', $meal)->assertCreated();
    assertMatchesContract($response, 'post', '/meals');
});

it('erases the author from contributions when the account is deleted', function (): void {
    config(['services.cloudinary' => []]);
    $author = User::factory()->create();
    crewOf($author);
    Sanctum::actingAs($author);
    $place = communityPlaceInput();
    $this->postJson('/api/v1/places', $place)->assertCreated();
    $itemId = $this->postJson("/api/v1/places/{$place['id']}/menu-items", ['items' => [communityItemInput()]])
        ->assertCreated()->json('data.0.id');

    $this->deleteJson('/api/v1/profile')->assertNoContent();

    expect(DB::table('contributions')->whereNull('author_id')->count())->toBe(2)
        ->and(DB::table('contributions')->where('subject_id', $place['id'])->exists())->toBeTrue()
        ->and(DB::table('contributions')->where('subject_id', $itemId)->exists())->toBeTrue()
        ->and(User::findOrFail($author->id)->name)->toBe('Ancien membre');
});

it('does not add history on replay or refused change', function (): void {
    $author = User::factory()->create();
    crewOf($author);
    Sanctum::actingAs($author);
    $place = communityPlaceInput();
    $item = communityItemInput();

    $this->postJson('/api/v1/places', $place)->assertCreated();
    $this->postJson('/api/v1/places', [...$place, 'name' => 'Autre nom'])->assertOk()
        ->assertJsonPath('data.name', 'Chez Lala');
    $this->postJson("/api/v1/places/{$place['id']}/menu-items", ['items' => [$item]])->assertCreated();
    $this->postJson("/api/v1/places/{$place['id']}/menu-items", ['items' => [$item]])->assertOk();
    $this->patchJson("/api/v1/places/{$place['id']}", ['latitude' => -13.0, 'longitude' => 49.5])
        ->assertUnprocessable();

    expect(DB::table('contributions')->where('subject_id', $place['id'])->count())->toBe(1)
        ->and(DB::table('contributions')->where('subject_id', $item['id'])->count())->toBe(1)
        ->and(DB::table('contributions')->count())->toBe(2);
});

it('keeps a pending place readable for the crew that ate there after its author left', function (): void {
    $author = User::factory()->create();
    $mate = User::factory()->create();
    $crew = crewOf($author, $mate);
    $place = Place::factory()->create(['author_id' => $author->id, 'is_pending' => true]);
    Meal::factory()->create(['crew_id' => $crew->id, 'place_id' => $place->id, 'author_id' => $mate->id]);
    DB::table('crew_members')->where('user_id', $author->id)->delete();

    Sanctum::actingAs($mate);
    expect(array_column($this->getJson('/api/v1/sync')->assertOk()->json('places'), 'id'))->toContain($place->id);

    crewOf($stranger = User::factory()->create());
    Sanctum::actingAs($stranger);
    expect(array_column($this->getJson('/api/v1/sync')->assertOk()->json('places'), 'id'))->not->toContain($place->id);
});
