<?php

declare(strict_types=1);

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Data\GoogleIdentity;
use App\Domain\Accounts\Exceptions\InvalidGoogleToken;
use App\Domain\Accounts\Models\User;
use Illuminate\Support\Str;

function fakeGoogle(?GoogleIdentity $identity): void
{
    app()->instance(GoogleTokenVerifier::class, new class($identity) implements GoogleTokenVerifier
    {
        public function __construct(private readonly ?GoogleIdentity $identity) {}

        public function verify(string $idToken): GoogleIdentity
        {
            return $this->identity ?? throw new InvalidGoogleToken;
        }
    });
}

function identity(string $name = 'Soa'): GoogleIdentity
{
    return new GoogleIdentity('google-1', 'soa@example.com', $name, 'https://example.com/a.png');
}

it('creates the account on the first sign in', function (): void {
    fakeGoogle(identity());

    $response = $this->postJson('/api/v1/auth/google', ['idToken' => 'x'])->assertCreated();

    assertMatchesContract($response, 'post', '/auth/google');
    $user = User::sole();
    expect(Str::isUuid($user->id, 7))->toBeTrue()
        ->and($user->google_id)->toBe('google-1')
        ->and($response->json('token'))->toBeString();
});

it('finds the account again and keeps the name chosen in the app', function (): void {
    fakeGoogle(identity());
    $this->postJson('/api/v1/auth/google', ['idToken' => 'x']);
    User::sole()->update(['name' => 'Choisi', 'avatar_url' => null]);

    fakeGoogle(identity('Soa R.'));
    $response = $this->postJson('/api/v1/auth/google', ['idToken' => 'x'])->assertOk();

    assertMatchesContract($response, 'post', '/auth/google');
    expect(User::sole()->only('name', 'avatar_url'))->toBe(['name' => 'Choisi', 'avatar_url' => 'https://example.com/a.png']);
});

it('refuses a token Google did not vouch for', function (): void {
    fakeGoogle(null);

    $response = $this->postJson('/api/v1/auth/google', ['idToken' => 'x'])
        ->assertUnauthorized()->assertJsonPath('code', 'invalid_google_token');

    assertMatchesContract($response, 'post', '/auth/google');
    expect(User::count())->toBe(0);
});

it('requires a token', function (): void {
    $response = $this->postJson('/api/v1/auth/google')->assertUnprocessable();

    assertMatchesContract($response, 'post', '/auth/google');
});

it('limits sign in attempts', function (): void {
    fakeGoogle(null);

    foreach (range(1, 10) as $attempt) {
        $this->postJson('/api/v1/auth/google', ['idToken' => 'x']);
    }

    $response = $this->postJson('/api/v1/auth/google', ['idToken' => 'x'])
        ->assertTooManyRequests()->assertJsonPath('code', 'too_many_attempts');

    assertMatchesContract($response, 'post', '/auth/google');
});

it('revokes only the current token on sign out', function (): void {
    $user = User::factory()->create();
    $current = $user->createToken('android')->plainTextToken;
    $other = $user->createToken('android')->plainTextToken;

    $response = $this->withToken($current)->deleteJson('/api/v1/auth/session')->assertNoContent();

    assertMatchesContract($response, 'delete', '/auth/session');
    app('auth')->forgetGuards();
    $this->withToken($current)->getJson('/api/v1/crews/current')->assertUnauthorized();
    app('auth')->forgetGuards();
    $this->withToken($other)->getJson('/api/v1/crews/current')->assertNotFound();
});
