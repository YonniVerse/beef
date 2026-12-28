<?php

declare(strict_types=1);

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Data\GoogleIdentity;
use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Menu\Exceptions\MenuItemNotFound;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Notifications\Models\Device;
use App\Domain\Places\Exceptions\PlaceInUse;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;
use App\Http\Middleware\HandleInertiaRequests;
use Illuminate\Support\Str;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;
use Tests\TestCase;

function adminSession(): User
{
    $admin = User::factory()->create(['email' => 'admin@example.com']);
    config(['admin.emails' => [$admin->email]]);

    return $admin;
}

function csrfRequest(TestCase $test, string $method, string $url, array $data = []): TestResponse
{
    $token = Str::random(40);

    return $test->withSession(['_token' => $token])->withHeaders([
        'X-CSRF-TOKEN' => $token,
        'Referer' => '/admin/cards',
        'X-Inertia' => 'true',
        'X-Inertia-Version' => hash_file('xxh128', public_path('build/manifest.json')),
        'X-Requested-With' => 'XMLHttpRequest',
    ])->{$method}($url, $data);
}

it('keeps CSRF protection active for admin writes', function (): void {
    $this->actingAs(adminSession(), 'web');

    $this->post('/admin/logout')->assertRedirect();
    $this->post('/admin/cards/preview', ['text' => '{}'])->assertRedirect();
});

it('keeps the selected place and returns a card preview payload', function (): void {
    $admin = adminSession();
    $place = Place::factory()->create();
    $card = [
        'place' => ['name' => $place->name],
        'currency' => 'MGA',
        'sections' => [[
            'name' => 'Pizzas',
            'category' => 'pizza',
            'items' => [['name' => 'Margherita', 'prices' => [['price' => 12000]]]],
        ]],
    ];

    $response = csrfRequest($this->actingAs($admin, 'web'), 'post', '/admin/cards/preview', [
        'placeId' => $place->id,
        'text' => json_encode($card, JSON_THROW_ON_ERROR),
    ]);

    $response->assertOk()->assertHeader('X-Inertia');
    expect($response->json('props.preview.placeId'))->toBe($place->id)
        ->and($response->json('props.selectedPlaceId'))->toBe($place->id)
        ->and($response->json('props.places.*.id'))->toContain($place->id)
        ->and($response->json('props.preview.items.0.name'))->toBe('Margherita');
});

it('sends the current card and its prices to the admin page', function (): void {
    $place = Place::factory()->create();
    $item = MenuItem::factory()->create(['place_id' => $place->id, 'sizes' => [['label' => null, 'price' => 12000]]]);

    $response = $this->actingAs(adminSession(), 'web')
        ->withHeaders(['X-Inertia' => 'true', 'X-Inertia-Version' => hash_file('xxh128', public_path('build/manifest.json')), 'X-Requested-With' => 'XMLHttpRequest'])
        ->get('/admin/cards?placeId='.$place->id);

    $response->assertOk();
    expect($response->json('props.menuItems.0.id'))->toBe($item->id)
        ->and($response->json('props.menuItems.0.sizes.0.price'))->toBe(12000);
});

it('updates a place through the admin route', function (): void {
    $place = Place::factory()->create();

    csrfRequest($this->actingAs(adminSession(), 'web'), 'patch', "/admin/places/$place->id", [
        'name' => 'Lieu corrigé',
        'type' => $place->type->value,
        'address' => 'Nouvelle adresse',
        'latitude' => $place->latitude,
        'longitude' => $place->longitude,
    ])->assertRedirect();

    expect($place->fresh()->name)->toBe('Lieu corrigé');
});

it('revokes all app tokens and devices after confirmation', function (): void {
    $user = User::factory()->create();
    $token = $user->createToken('phone');
    Device::create(['user_id' => $user->id, 'session_id' => $token->accessToken->id, 'installation_id' => 'phone']);

    csrfRequest($this->actingAs(adminSession(), 'web'), 'delete', "/admin/accounts/$user->id/devices")
        ->assertRedirect();

    expect($user->tokens()->count())->toBe(0)->and(Device::count())->toBe(0);
});

it('does not expose crew member addresses in admin props', function (): void {
    $crew = Crew::factory()->create();
    $member = User::factory()->create(['email' => 'private@example.com']);
    CrewMember::factory()->for($crew)->for($member)->create();

    $response = $this->actingAs(adminSession(), 'web')->withHeaders([
        'X-Inertia' => 'true', 'X-Inertia-Version' => hash_file('xxh128', public_path('build/manifest.json')), 'X-Requested-With' => 'XMLHttpRequest',
    ])->get('/admin/crews');

    $response->assertOk()->assertJsonMissing(['email' => $member->email]);
});

it('does not let an app token access the admin as the other guard', function (): void {
    $user = User::factory()->create();
    Sanctum::actingAs($user);

    $this->get('/admin/cards')->assertRedirect('/admin/login');

});

it('does not let a web admin session access the app API', function (): void {
    $this->actingAs(adminSession(), 'web')->get('/api/v1/profile')->assertUnauthorized();
});

it('rejects an oversized menu import', function (): void {
    $this->actingAs(adminSession(), 'web');
    $token = Str::random(40);

    $this->withSession(['_token' => $token])->withHeaders([
        'X-CSRF-TOKEN' => $token,
        'Referer' => '/admin/cards',
    ])
        ->post('/admin/cards/preview', ['text' => str_repeat('x', 2_000_001)])
        ->assertRedirect('/admin/cards');
});

it('redirects malformed admin input with a visible error', function (): void {
    $admin = adminSession();

    csrfRequest($this->actingAs($admin, 'web'), 'post', '/admin/cards/preview', ['text' => 'pas du json'])
        ->assertRedirect('/admin/cards');

    $this->withHeaders(['X-Inertia' => 'true', 'X-Requested-With' => 'XMLHttpRequest'])
        ->get('/admin/cards')
        ->assertJsonPath('props.flash.error', 'La carte doit être un JSON valide.');
});

it('redirects each admin domain error with its translated message', function (): void {
    $admin = adminSession();
    $test = $this;
    $assertError = function (string $url, array $data, string $message) use ($admin, $test): void {
        csrfRequest($test->actingAs($admin, 'web'), 'patch', $url, $data)
            ->assertRedirect('/admin/cards');

        $test->withHeaders(['X-Inertia' => 'true', 'X-Requested-With' => 'XMLHttpRequest'])
            ->get('/admin/cards')
            ->assertJsonPath('props.flash.error', $message);
    };

    $place = Place::factory()->create();
    $usedPlace = Place::factory()->create();
    MenuItem::factory()->create(['place_id' => $usedPlace->id]);

    $assertError(
        '/admin/menu-items/00000000-0000-0000-0000-000000000000',
        ['sizes' => [['label' => null, 'price' => 10000]]],
        __('errors.'.MenuItemNotFound::CODE),
    );
    $assertError(
        "/admin/places/$place->id",
        ['latitude' => 0, 'longitude' => 0],
        __('errors.'.PlaceOutOfCity::CODE),
    );
    $assertError(
        "/admin/places/$usedPlace->id",
        ['type' => 'spot', 'latitude' => $usedPlace->latitude, 'longitude' => $usedPlace->longitude],
        __('errors.'.PlaceInUse::CODE),
    );
});

it('uses the Vite manifest as the Inertia version', function (): void {
    $middleware = app(HandleInertiaRequests::class);

    expect($middleware->version(request()))
        ->toBe(hash_file('xxh128', public_path('build/manifest.json')));
});

it('requires a verified Google identity for admin access', function (): void {
    $identity = new GoogleIdentity('google-id', 'admin@example.com', 'Admin', null, false);
    app()->instance(GoogleTokenVerifier::class, new class($identity) implements GoogleTokenVerifier
    {
        public function __construct(private readonly GoogleIdentity $identity) {}

        public function verify(string $idToken): GoogleIdentity
        {
            return $this->identity;
        }
    });
    config(['admin.emails' => ['admin@example.com']]);

    $this->post('/admin/login', ['idToken' => 'token'])->assertRedirect('/admin/login');
});
