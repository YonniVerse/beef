<?php

declare(strict_types=1);

use App\Domain\Accounts\Actions\RevokeUserSessions;
use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Data\GoogleIdentity;
use App\Domain\Accounts\Models\AccountDeletion;
use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Database\QueryException;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

function auditMenuItem(string $name = 'Plat'): array
{
    return ['id' => (string) Str::uuid7(), 'name' => $name, 'category' => 'main'];
}

function auditCreateMenuItems(string $placeId, int $count, ?string $authorId = null): void
{
    foreach (range(1, $count) as $number) {
        MenuItem::create([
            'place_id' => $placeId, 'author_id' => $authorId, 'name' => "Plat $number", 'category' => 'main',
            'sizes' => [['label' => null, 'price' => 10000]],
        ]);
    }
}

function auditGoogleIdentity(): void
{
    app()->instance(GoogleTokenVerifier::class, new class implements GoogleTokenVerifier
    {
        public function verify(string $idToken): GoogleIdentity
        {
            return new GoogleIdentity('google-1', 'soa@example.com', 'Soa', 'https://example.com/a.png');
        }
    });
}

function auditPlaceInput(string $name): array
{
    return [
        'id' => (string) Str::uuid7(), 'name' => $name, 'type' => 'restaurant',
        'latitude' => -12.5, 'longitude' => 49.5,
    ];
}

it('refuses more than 400 active dishes on one card', function (): void {
    $user = User::factory()->create();
    $place = Place::factory()->create();
    auditCreateMenuItems($place->id, 400);
    Sanctum::actingAs($user);

    $response = $this->postJson("/api/v1/places/$place->id/menu-items", ['items' => [auditMenuItem()]])
        ->assertConflict()->assertJsonPath('code', 'menu_limit_reached');

    assertMatchesContract($response, 'post', '/places/{place}/menu-items');
});

it('refuses more than 300 dish additions by the same person in 24 hours', function (): void {
    $user = User::factory()->create();
    $place = Place::factory()->create();
    auditCreateMenuItems($place->id, 300, $user->id);
    Sanctum::actingAs($user);

    $response = $this->postJson("/api/v1/places/$place->id/menu-items", ['items' => [auditMenuItem()]])
        ->assertTooManyRequests()->assertJsonPath('code', 'menu_daily_limit_reached');

    assertMatchesContract($response, 'post', '/places/{place}/menu-items');
});

it('refuses a blocked person from adding or changing a dish', function (): void {
    $user = User::factory()->create(['google_id' => 'google-1', 'is_adding_blocked' => true]);
    $place = Place::factory()->create();
    $item = MenuItem::factory()->create(['place_id' => $place->id]);
    Sanctum::actingAs($user);

    $this->postJson("/api/v1/places/$place->id/menu-items", ['items' => [auditMenuItem()]])
        ->assertForbidden()->assertJsonPath('code', 'adding_blocked');
    $this->patchJson("/api/v1/menu-items/$item->id", ['note' => 'Correction'])
        ->assertForbidden()->assertJsonPath('code', 'adding_blocked');
});

it('restores the blocked state and the place limit after account recreation', function (): void {
    config(['services.cloudinary' => []]);
    $user = User::factory()->create(['google_id' => 'google-1', 'is_adding_blocked' => true]);
    Place::factory()->count(5)->create(['author_id' => $user->id]);
    Sanctum::actingAs($user);
    $this->deleteJson('/api/v1/profile')->assertNoContent();

    auditGoogleIdentity();
    $response = $this->postJson('/api/v1/auth/google', ['idToken' => 'x'])->assertCreated();
    $recreated = User::where('google_id', 'google-1')->sole();

    expect($recreated->is_adding_blocked)->toBeTrue();
    Sanctum::actingAs($recreated);
    $place = auditPlaceInput('Nouveau lieu');
    $this->postJson('/api/v1/places', $place)->assertCreated()->assertJsonPath('data.isPending', true);
    expect($response->json('user.id'))->toBe($recreated->id);
});

it('refuses to leave a revealed meal', function (): void {
    [$user, $mate, $other] = User::factory()->count(3)->create()->all();
    $crew = crewOf($user, $mate, $other);
    $meal = mealOf($crew, [$user, $mate, $other], ['was_revealed' => true]);
    Sanctum::actingAs($user);

    $response = $this->deleteJson("/api/v1/meals/$meal->id/participation")
        ->assertConflict()->assertJsonPath('code', 'meal_revealed');

    assertMatchesContract($response, 'delete', '/meals/{meal}/participation');
});

it('rejects an API request over 256 KiB without changing admin imports', function (): void {
    $user = User::factory()->create();
    Sanctum::actingAs($user);

    $this->postJson('/api/v1/places', [
        'id' => (string) Str::uuid7(), 'name' => 'Lieu', 'type' => 'restaurant',
        'latitude' => -12.5, 'longitude' => 49.5, 'aliases' => [str_repeat('x', 300_000)],
    ])->assertStatus(413);
});

it('forgets the fingerprint of an unblocked account after 30 days, and after a day on places', function (): void {
    config(['services.cloudinary' => []]);
    foreach (['old' => false, 'blocked' => true] as $key => $isBlocked) {
        AccountDeletion::create(['google_id_hash' => $key, 'deleted_at' => now()->subDays(31), 'is_adding_blocked' => $isBlocked]);
        Place::factory()->create(['author_key' => $key, 'created_at' => now()->subDays(2)]);
    }
    Place::factory()->create(['author_key' => 'today']);
    Sanctum::actingAs(User::factory()->create(['google_id' => 'google-1']));

    $this->deleteJson('/api/v1/profile')->assertNoContent();

    expect(AccountDeletion::whereKey('old')->exists())->toBeFalse()
        ->and(AccountDeletion::whereKey('blocked')->exists())->toBeTrue()
        ->and(Place::whereNotNull('author_key')->pluck('author_key')->all())->toBe(['today']);
});

it('accepts a replayed addition on a full card', function (): void {
    Sanctum::actingAs(User::factory()->create());
    $place = Place::factory()->create();
    $dish = auditMenuItem('Dernier plat');
    $this->postJson("/api/v1/places/$place->id/menu-items", ['items' => [$dish]])->assertSuccessful();
    auditCreateMenuItems($place->id, 400);

    $this->postJson("/api/v1/places/$place->id/menu-items", ['items' => [$dish]])->assertSuccessful();
});

it('stops repeated visits to the admin login before writing a session', function (): void {
    config(['session.driver' => 'database']);
    foreach (range(1, 65) as $visit) {
        $response = $this->flushSession()->get('/admin/login');
    }

    $response->assertTooManyRequests();
    expect(DB::table('sessions')->count())->toBeLessThanOrEqual(60);
});

it('keeps personal values out of a failed query message', function (): void {
    $insert = fn () => DB::table('users')->insert(['id' => 'mauvais', 'email' => 'secrete@example.com']);

    expect($insert)->toThrow(fn (QueryException $exception) => expect($exception->getMessage())->not->toContain('secrete@example.com'));
});

it('closes the admin session with the phones', function (): void {
    [$user, $other] = User::factory()->count(2)->create()->all();
    foreach ([$user, $other] as $account) {
        DB::table('sessions')->insert(['id' => $account->id, 'user_id' => $account->id, 'payload' => '', 'last_activity' => time()]);
    }

    app(RevokeUserSessions::class)->handle($user);

    expect(DB::table('sessions')->pluck('user_id')->all())->toBe([$other->id]);
});
