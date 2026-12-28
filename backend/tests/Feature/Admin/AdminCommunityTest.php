<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\RecordContribution;
use App\Domain\Community\Models\Contribution;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

function communityAdmin(): User
{
    $admin = User::factory()->create(['email' => 'admin@example.com']);
    config(['admin.emails' => [$admin->email]]);

    return $admin;
}

function communityWrite(TestCase $test, string $method, string $url, array $data = []): TestResponse
{
    $token = Str::random(40);

    return $test->withSession(['_token' => $token])->withHeaders([
        'X-CSRF-TOKEN' => $token,
        'Referer' => '/admin/community',
        'X-Inertia' => 'true',
        'X-Inertia-Version' => hash_file('xxh128', public_path('build/manifest.json')),
        'X-Requested-With' => 'XMLHttpRequest',
    ])->{$method}($url, $data);
}

function communityPage(TestCase $test, User $admin, string $url): TestResponse
{
    return $test->actingAs($admin, 'web')->withHeaders([
        'X-Inertia' => 'true',
        'X-Inertia-Version' => hash_file('xxh128', public_path('build/manifest.json')),
        'X-Requested-With' => 'XMLHttpRequest',
    ])->get($url)->assertOk();
}

it('shows 50 recent contributions per page with filters and the pending count', function (): void {
    $admin = communityAdmin();
    $contributor = User::factory()->create(['name' => 'Auteur Public', 'email' => 'private@example.com']);
    $pending = Place::factory()->create(['author_id' => $contributor->id, 'is_pending' => true]);
    $otherPlace = Place::factory()->create(['author_id' => $contributor->id]);
    $item = MenuItem::factory()->create(['place_id' => $pending->id, 'author_id' => $contributor->id]);

    Contribution::create([
        'subject_type' => 'place', 'subject_id' => $pending->id, 'author_id' => $contributor->id,
        'kind' => 'create', 'after' => ['name' => $pending->name],
    ]);
    for ($index = 0; $index < 49; $index++) {
        Contribution::create([
            'subject_type' => 'place', 'subject_id' => $otherPlace->id, 'author_id' => $contributor->id,
            'kind' => 'update', 'before' => ['name' => 'Avant '.$index], 'after' => ['name' => 'Après '.$index],
        ]);
    }
    for ($index = 0; $index < 5; $index++) {
        Contribution::create([
            'subject_type' => 'menu_item', 'subject_id' => $item->id, 'author_id' => $contributor->id,
            'kind' => 'update', 'before' => ['name' => 'Plat '.$index], 'after' => ['name' => 'Plat neuf '.$index],
        ]);
    }

    $first = communityPage($this, $admin, '/admin/community');
    expect($first->json('props.contributions.data'))->toHaveCount(50)
        ->and($first->json('props.contributions.total'))->toBe(55)
        ->and($first->json('props.contributions.last_page'))->toBe(2)
        ->and($first->json('props.pendingCount'))->toBe(1)
        ->and($first->getContent())->not->toContain('private@example.com');

    $second = communityPage($this, $admin, '/admin/community?page=2');
    expect($second->json('props.contributions.data'))->toHaveCount(5);

    $places = communityPage($this, $admin, '/admin/community?filter=places');
    expect($places->json('props.contributions.total'))->toBe(50);
    $items = communityPage($this, $admin, '/admin/community?filter=menu_items');
    expect($items->json('props.contributions.total'))->toBe(5);
    $pendingOnly = communityPage($this, $admin, '/admin/community?filter=pending');
    expect($pendingOnly->json('props.contributions.total'))->toBe(1)
        ->and($pendingOnly->json('props.contributions.data.0.subjectId'))->toBe($pending->id);
});

it('lists the most recent contribution first', function (): void {
    $admin = communityAdmin();
    $place = Place::factory()->create();
    $old = Contribution::create([
        'subject_type' => 'place', 'subject_id' => $place->id, 'kind' => 'update',
        'before' => ['name' => 'A'], 'after' => ['name' => 'B'],
    ]);
    $new = Contribution::create([
        'subject_type' => 'place', 'subject_id' => $place->id, 'kind' => 'update',
        'before' => ['name' => 'B'], 'after' => ['name' => 'C'],
    ]);
    Contribution::whereKey($old->id)->update(['created_at' => now()->subHour()]);
    Contribution::whereKey($new->id)->update(['created_at' => now()]);

    $page = communityPage($this, $admin, '/admin/community');

    expect($page->json('props.contributions.data.0.id'))->toBe($new->id)
        ->and($page->json('props.contributions.data.1.id'))->toBe($old->id);
});

it('accepts, hides, shows, verifies and blocks from the community routes', function (): void {
    $admin = communityAdmin();
    $author = User::factory()->create();
    crewOf($author);
    $place = Place::factory()->create(['author_id' => $author->id, 'is_pending' => true]);
    $this->actingAs($admin, 'web');

    communityWrite($this, 'post', "/admin/community/places/{$place->id}/accept")->assertRedirect();
    expect($place->fresh()->is_pending)->toBeFalse()
        ->and(Contribution::where('subject_id', $place->id)->where('kind', 'update')->firstOrFail()->author_id)
        ->toBe($admin->id);

    communityWrite($this, 'post', "/admin/community/places/{$place->id}/hide")->assertRedirect();
    expect($place->fresh()->is_hidden)->toBeTrue();
    communityWrite($this, 'post', "/admin/community/places/{$place->id}/show")->assertRedirect();
    expect($place->fresh()->is_hidden)->toBeFalse();

    communityWrite($this, 'post', "/admin/community/places/{$place->id}/verify")->assertRedirect();
    expect($place->fresh()->is_verified)->toBeTrue();

    communityWrite($this, 'post', "/admin/community/accounts/{$author->id}/block")->assertRedirect();
    expect($author->fresh()->is_adding_blocked)->toBeTrue();
    app('auth')->forgetGuards();
    Sanctum::actingAs($author);
    $this->postJson('/api/v1/places', [
        'id' => (string) Str::uuid7(), 'name' => 'Lieu bloqué', 'type' => 'restaurant',
        'latitude' => -12.5, 'longitude' => 49.5,
    ])->assertCreated()->assertJsonPath('data.isPending', true);

    app('auth')->forgetGuards();
    $this->actingAs($admin, 'web');
    communityWrite($this, 'post', "/admin/community/accounts/{$author->id}/unblock")->assertRedirect();
    expect($author->fresh()->is_adding_blocked)->toBeFalse();
});

it('records admin changes, lets admin edit a verified place and dates an admin price change', function (): void {
    $admin = communityAdmin();
    $author = User::factory()->create();
    $place = Place::factory()->create([
        'author_id' => $author->id, 'name' => 'Lieu vérifié', 'is_verified' => true,
    ]);
    $item = MenuItem::factory()->create([
        'place_id' => $place->id, 'sizes' => [['label' => null, 'price' => 10000]],
        'is_from_community' => false, 'price_changed_at' => null,
    ]);
    $this->actingAs($admin, 'web');

    communityWrite($this, 'patch', "/admin/places/{$place->id}", ['name' => 'Lieu corrigé'])->assertRedirect();
    $placeChange = Contribution::where('subject_id', $place->id)->sole();
    expect($place->fresh()->name)->toBe('Lieu corrigé')
        ->and($placeChange->author_id)->toBe($admin->id)
        ->and($placeChange->before)->toBe(['name' => 'Lieu vérifié'])
        ->and($placeChange->after)->toBe(['name' => 'Lieu corrigé']);

    communityWrite($this, 'patch', "/admin/menu-items/{$item->id}", [
        'sizes' => [['label' => null, 'price' => 15000]],
    ])->assertRedirect();
    $item->refresh();
    $itemChange = Contribution::where('subject_id', $item->id)->sole();
    expect($item->price_changed_at)->not->toBeNull()
        ->and($item->is_from_community)->toBeFalse()
        ->and($itemChange->author_id)->toBe($admin->id)
        ->and($itemChange->before)->toBe([
            'sizes' => [['label' => null, 'price' => 10000]], 'price_changed_at' => null,
        ])
        ->and($itemChange->after)->toBe([
            'sizes' => [['label' => null, 'price' => 15000]],
            'price_changed_at' => $item->price_changed_at->toIso8601String(),
        ]);

    Sanctum::actingAs($author);
    $this->patchJson("/api/v1/places/{$place->id}", ['name' => 'Membre interdit'])
        ->assertConflict()->assertJsonPath('code', 'place_verified');
});

it('cancels a creation by hiding the place or retiring the dish without deleting anything', function (): void {
    $admin = communityAdmin();
    $author = User::factory()->create();
    crewOf($author);
    Sanctum::actingAs($author);
    $placeId = $this->postJson('/api/v1/places', [
        'id' => (string) Str::uuid7(), 'name' => 'Création', 'type' => 'restaurant',
        'latitude' => -12.5, 'longitude' => 49.5,
    ])->assertCreated()->json('data.id');
    $itemId = $this->postJson("/api/v1/places/$placeId/menu-items", ['items' => [[
        'id' => (string) Str::uuid7(), 'name' => 'Plat créé', 'category' => 'main',
    ]]])->assertCreated()->json('data.0.id');
    $placeContribution = Contribution::where('subject_id', $placeId)->where('kind', 'create')->sole();
    $itemContribution = Contribution::where('subject_id', $itemId)->where('kind', 'create')->sole();

    app('auth')->forgetGuards();
    $this->actingAs($admin, 'web');
    communityWrite($this, 'post', "/admin/community/contributions/{$placeContribution->id}/cancel")->assertRedirect();
    communityWrite($this, 'post', "/admin/community/contributions/{$itemContribution->id}/cancel")->assertRedirect();

    expect(Place::find($placeId)?->is_hidden)->toBeTrue()
        ->and(MenuItem::find($itemId)?->is_retired)->toBeTrue()
        ->and($placeContribution->fresh()->cancelled_at)->not->toBeNull()
        ->and($itemContribution->fresh()->cancelled_at)->not->toBeNull();

    communityWrite($this, 'post', "/admin/community/contributions/{$placeContribution->id}/cancel")->assertRedirect();
    communityPage($this, $admin, '/admin/community')->assertJsonPath(
        'props.flash.error', __('errors.contribution_already_cancelled'),
    );
});

it('restores previous values on cancel and refuses when the value changed since', function (): void {
    $admin = communityAdmin();
    $author = User::factory()->create();
    crewOf($author);
    Sanctum::actingAs($author);
    $placeId = $this->postJson('/api/v1/places', [
        'id' => (string) Str::uuid7(), 'name' => 'Nom A', 'type' => 'restaurant',
        'latitude' => -12.5, 'longitude' => 49.5,
    ])->assertCreated()->json('data.id');
    $this->patchJson("/api/v1/places/$placeId", ['name' => 'Nom B'])->assertOk();
    $firstUpdate = Contribution::where('subject_id', $placeId)->where('kind', 'update')->sole();
    expect($firstUpdate->before)->toBe(['name' => 'Nom A'])
        ->and($firstUpdate->after)->toBe(['name' => 'Nom B']);
    $this->patchJson("/api/v1/places/$placeId", ['name' => 'Nom C'])->assertOk();
    $secondUpdate = Contribution::where('subject_id', $placeId)->where('kind', 'update')
        ->whereKeyNot($firstUpdate->id)->sole();

    app('auth')->forgetGuards();
    $this->actingAs($admin, 'web');
    communityWrite($this, 'post', "/admin/community/contributions/{$firstUpdate->id}/cancel")->assertRedirect();
    expect(Place::findOrFail($placeId)->name)->toBe('Nom C');
    communityPage($this, $admin, '/admin/community')
        ->assertJsonPath('props.flash.error', __('errors.contribution_conflict'))
        ->assertJsonPath('props.contributions.data.0.cancelledAt', null);

    communityWrite($this, 'post', "/admin/community/contributions/{$secondUpdate->id}/cancel")->assertRedirect();
    expect(Place::findOrFail($placeId)->name)->toBe('Nom B');
    communityWrite($this, 'post', "/admin/community/contributions/{$firstUpdate->id}/cancel")->assertRedirect();
    expect(Place::findOrFail($placeId)->name)->toBe('Nom A')
        ->and($firstUpdate->fresh()->cancelled_at)->not->toBeNull();
});

it('records one summary row for a full menu import and nothing on replay', function (): void {
    $admin = communityAdmin();
    $place = Place::factory()->create(['name' => 'Carte importée']);
    $card = [
        'place' => ['name' => $place->name], 'currency' => 'MGA',
        'sections' => [[
            'name' => 'Plats', 'category' => 'main',
            'items' => [
                ['name' => 'Mine sao', 'prices' => [['label' => null, 'price' => 12000]]],
                ['name' => 'Riz cantonais', 'prices' => [['label' => null, 'price' => 15000]]],
            ],
        ]],
    ];
    $this->actingAs($admin, 'web');

    communityWrite($this, 'post', '/admin/cards/import', [
        'placeId' => $place->id, 'card' => json_encode($card, JSON_THROW_ON_ERROR),
    ])->assertRedirect();
    $contributions = Contribution::where('kind', 'import')->get();
    expect($contributions)->toHaveCount(1)
        ->and($contributions->first()->author_id)->toBe($admin->id)
        ->and($contributions->first()->after['added'])->toHaveCount(2)
        ->and(MenuItem::where('place_id', $place->id)->where('is_from_community', false)->count())->toBe(2)
        ->and(MenuItem::where('place_id', $place->id)->whereNull('price_changed_at')->count())->toBe(2);

    communityWrite($this, 'post', '/admin/cards/import', [
        'placeId' => $place->id, 'card' => json_encode($card, JSON_THROW_ON_ERROR),
    ])->assertRedirect();
    expect(Contribution::where('kind', 'import')->count())->toBe(1);
});

it('reserves every community route to the admin', function (string $method, string $url): void {
    $target = (string) Str::uuid7();
    $route = str_replace('{id}', $target, $url);
    communityWrite($this, $method, $route, ['isHidden' => true])->assertRedirect('/admin/login');

    $user = User::factory()->create();
    $this->actingAs($user, 'web');
    communityWrite($this, $method, $route, ['isHidden' => true])->assertRedirect('/admin/login');

    app('auth')->forgetGuards();
    Sanctum::actingAs($user);
    communityWrite($this, $method, $route, ['isHidden' => true])->assertRedirect('/admin/login');
})->with([
    ['post', '/admin/community/contributions/{id}/cancel'],
    ['post', '/admin/community/places/{id}/accept'],
    ['post', '/admin/community/places/{id}/hide'],
    ['post', '/admin/community/places/{id}/show'],
    ['post', '/admin/community/places/{id}/verify'],
    ['post', '/admin/community/accounts/{id}/block'],
    ['post', '/admin/community/accounts/{id}/unblock'],
]);

it('sends the dishes again to every crew when a pending place is accepted', function (): void {
    $place = Place::factory()->create(['author_id' => User::factory()->create()->id, 'is_pending' => true]);
    $dish = MenuItem::factory()->create(['place_id' => $place->id]);
    // Tout le test tient dans une transaction : la date montre l'écriture, qui change le numéro de synchronisation.
    $this->travel(1)->hours();

    communityWrite($this->actingAs(communityAdmin(), 'web'), 'post', "/admin/community/places/$place->id/accept")->assertRedirect();

    expect($dish->fresh()->updated_at->gt($dish->updated_at))->toBeTrue();
});

it('never restores a photo that the storage has already erased', function (): void {
    $place = Place::factory()->create(['photo_public_id' => 'beef/places/new', 'photo_version' => 2, 'photo_format' => 'jpg']);

    expect(app(RecordContribution::class)->placeSnapshot($place))
        ->not->toHaveKeys(['photo_public_id', 'photo_version', 'photo_format']);
});
