<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Models\Device;
use App\Domain\Notifications\Models\Notification;
use Firebase\JWT\JWT;
use Firebase\JWT\Key;
use Illuminate\Http\Client\Request;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;

beforeEach(function (): void {
    Http::preventStrayRequests();
    config(['services.firebase.credentials' => firebaseCredentials()]);
    [$this->user, $this->mate] = User::factory()->count(2)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->session = $this->mate->createToken('android');
    Device::create(['user_id' => $this->mate->id, 'session_id' => $this->session->accessToken->id, 'installation_id' => 'phone']);
    $this->userToken = $this->user->createToken('android')->plainTextToken;
});

function firebaseKey(): OpenSSLAsymmetricKey
{
    static $key;

    return $key ??= openssl_pkey_new(['private_key_bits' => 2048]);
}

/** @param array<string, string> $changes */
function firebaseCredentials(array $changes = []): string
{
    openssl_pkey_export(firebaseKey(), $privateKey);

    return base64_encode(json_encode([
        'project_id' => 'beef-test', 'client_email' => 'push@example.com', 'private_key' => $privateKey, ...$changes,
    ]));
}

function fakeFirebase(int $status = 200, array $body = []): void
{
    Http::fake([
        'oauth2.googleapis.com/token' => Http::response(['access_token' => 'access', 'expires_in' => 3600]),
        'fcm.googleapis.com/*' => Http::response($body, $status),
    ]);
}

/** Une sortie proposée prévient l'autre membre. */
function proposeOuting(): void
{
    app('auth')->forgetGuards();
    test()->withToken(test()->userToken)->postJson('/api/v1/outings', [
        'id' => (string) Str::uuid7(), 'plannedAt' => now()->addDay()->toIso8601String(),
    ])->assertCreated();
}

it('sends a type and an identifier, nothing else', function (): void {
    fakeFirebase();

    proposeOuting();

    Http::assertSent(function (Request $request): bool {
        return $request->url() === 'https://fcm.googleapis.com/v1/projects/beef-test/messages:send'
            && $request->hasHeader('Authorization', 'Bearer access')
            && $request->data() === ['message' => [
                'fid' => 'phone',
                'data' => ['type' => 'outing_proposed', 'notificationId' => Notification::sole()->id],
                'android' => ['priority' => 'HIGH'],
            ]];
    });
});

it('signs its access request and keeps the answer until it expires', function (): void {
    fakeFirebase();
    proposeOuting();
    proposeOuting();
    Http::assertSentCount(3);

    $this->travel(59)->minutes();
    $this->travel(1)->minutes();
    proposeOuting();
    Http::assertSentCount(5);

    $this->travelBack();
    $assertion = Http::recorded(fn (Request $request): bool => str_contains($request->url(), 'oauth2'))->first()[0]['assertion'];
    $claims = JWT::decode($assertion, new Key(openssl_pkey_get_details(firebaseKey())['key'], 'RS256'));
    expect($claims->iss)->toBe('push@example.com')->and($claims->aud)->toBe('https://oauth2.googleapis.com/token')
        ->and($claims->scope)->toBe('https://www.googleapis.com/auth/firebase.messaging');
});

it('works without usable credentials', function (?string $credentials): void {
    Http::fake();
    config(['services.firebase.credentials' => $credentials]);

    proposeOuting();

    Http::assertNothingSent();
    expect(Notification::count())->toBe(1);
})->with([
    'absent' => [null],
    'empty' => [''],
    'not base64' => ['***'],
    'not JSON' => [base64_encode('hello')],
    'incomplete' => [base64_encode('{"project_id":"beef"}')],
    'unreadable key' => [fn (): string => firebaseCredentials(['private_key' => 'broken-key'])],
]);

it('never writes the key in the logs', function (): void {
    $lines = [];
    Log::listen(function ($message) use (&$lines): void {
        $lines[] = $message->message.json_encode($message->context);
    });
    config(['services.firebase.credentials' => firebaseCredentials(['private_key' => 'broken-key'])]);

    proposeOuting();

    expect($lines)->toHaveCount(1)->and($lines[0])->not->toContain('broken-key');
});

it('keeps the request successful when Firebase fails', function (Closure $fake): void {
    $fake();

    proposeOuting();

    expect(Notification::count())->toBe(1)->and(Device::count())->toBe(1);
})->with([
    'access refused' => [fn () => Http::fake(['oauth2.googleapis.com/*' => Http::response(status: 401)])],
    'access unreachable' => [fn () => Http::fake(['oauth2.googleapis.com/*' => Http::failedConnection()])],
    'access unreadable' => [fn () => Http::fake(['oauth2.googleapis.com/*' => Http::response('<html>')])],
    'sending fails' => [fn () => fakeFirebase(500)],
    'sending unreachable' => [fn () => Http::fake([
        'oauth2.googleapis.com/*' => Http::response(['access_token' => 'access', 'expires_in' => 3600]),
        'fcm.googleapis.com/*' => Http::failedConnection(),
    ])],
]);

it('asks for a new access after a refusal', function (): void {
    fakeFirebase(401);

    proposeOuting();
    proposeOuting();

    Http::assertSentCount(4);
});

it('forgets a phone the service no longer knows', function (): void {
    fakeFirebase(404, ['error' => ['details' => [['errorCode' => 'UNREGISTERED']]]]);

    proposeOuting();

    expect(Device::count())->toBe(0);
});

it('registers the phone of the session, replayable and movable', function (): void {
    $url = '/api/v1/devices/current';
    $response = $this->withToken($this->userToken)->putJson($url, ['installationId' => 'new'])->assertNoContent();
    $this->putJson($url, ['installationId' => 'new'])->assertNoContent();
    assertMatchesContract($response, 'put', '/devices/current');
    expect(Device::where('user_id', $this->user->id)->sole()->installation_id)->toBe('new');

    // Un autre compte sur le même téléphone : l'ancien ne reçoit plus rien.
    $this->putJson($url, ['installationId' => 'phone'])->assertNoContent();
    expect(Device::sole()->only('user_id', 'installation_id'))->toBe(['user_id' => $this->user->id, 'installation_id' => 'phone']);

    assertMatchesContract($this->putJson($url)->assertUnprocessable(), 'put', '/devices/current');
});

it('forgets the phone on sign out and on departure', function (string $url): void {
    $this->withToken($this->session->plainTextToken)->deleteJson("/api/v1/$url")->assertNoContent();

    expect(Device::count())->toBe(0);
})->with(['auth/session', 'crews/current/membership']);

it('deletes notifications after 90 days', function (): void {
    fakeFirebase();
    Notification::factory()->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id, 'occurred_at' => now()->subDays(91)]);
    $kept = Notification::factory()->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id, 'occurred_at' => now()->subDays(89)]);

    proposeOuting();

    expect(Notification::where('user_id', $this->user->id)->pluck('id')->all())->toBe([$kept->id]);
});
