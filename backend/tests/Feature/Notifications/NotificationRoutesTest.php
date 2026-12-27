<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Models\Notification;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate] = User::factory()->count(2)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    [$this->first, $this->second, $this->third] = Notification::factory()->count(3)
        ->create(['user_id' => $this->user->id, 'crew_id' => $this->crew->id])->sortBy('id')->values()->all();
    $this->theirs = Notification::factory()->create(['user_id' => $this->mate->id, 'crew_id' => $this->crew->id]);
    Sanctum::actingAs($this->user);
});

it('marks one as read, keeping the first reading time', function (): void {
    $this->freezeSecond();
    $response = $this->putJson("/api/v1/notifications/{$this->first->id}/read")->assertNoContent();
    assertMatchesContract($response, 'put', '/notifications/{notification}/read');
    $readAt = now();

    $this->travel(1)->hours();
    $this->putJson("/api/v1/notifications/{$this->first->id}/read")->assertNoContent();

    expect($this->first->fresh()->read_at->equalTo($readAt))->toBeTrue()->and($this->second->fresh()->read_at)->toBeNull();
});

it('hides the notification of someone else', function (Closure $id): void {
    $response = $this->putJson('/api/v1/notifications/'.$id->call($this).'/read')
        ->assertNotFound()->assertJsonPath('code', 'notification_not_found');

    assertMatchesContract($response, 'put', '/notifications/{notification}/read');
    expect($this->theirs->fresh()->read_at)->toBeNull();
})->with([
    'a crew mate' => [fn (): string => $this->theirs->id],
    'unknown' => [fn (): string => (string) Str::uuid7()],
    'not an identifier' => [fn (): string => 'abc'],
]);

it('marks all as read, up to the last one seen', function (): void {
    $response = $this->putJson('/api/v1/notifications/read', ['lastId' => $this->second->id])->assertNoContent();
    $this->putJson('/api/v1/notifications/read', ['lastId' => $this->second->id])->assertNoContent();

    assertMatchesContract($response, 'put', '/notifications/read');
    // Arrivée après l'affichage de la liste, la dernière reste à lire.
    expect(Notification::whereNull('read_at')->pluck('id')->all())->toEqualCanonicalizing([$this->third->id, $this->theirs->id]);
    assertMatchesContract($this->putJson('/api/v1/notifications/read')->assertUnprocessable(), 'put', '/notifications/read');
});

it('needs a token', function (string $method, string $path, string $contract): void {
    app('auth')->forgetGuards();

    assertMatchesContract($this->json($method, "/api/v1$path")->assertUnauthorized(), strtolower($method), $contract);
})->with([
    ['PUT', '/notifications/read', '/notifications/read'],
    ['PUT', '/notifications/abc/read', '/notifications/{notification}/read'],
    ['PUT', '/devices/current', '/devices/current'],
    ['GET', '/profile', '/profile'],
    ['PATCH', '/profile', '/profile'],
    ['DELETE', '/profile', '/profile'],
    ['PUT', '/profile/notifications', '/profile/notifications'],
]);
