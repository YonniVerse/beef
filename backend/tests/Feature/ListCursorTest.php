<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use Laravel\Sanctum\Sanctum;

it('refuses a forged cursor on every list', function (string $path, array $position): void {
    Sanctum::actingAs($user = User::factory()->create());
    crewOf($user, User::factory()->create());
    $cursor = base64_encode((string) json_encode([...$position, '_pointsToNextItems' => true]));

    $response = $this->getJson("/api/v1$path?cursor=".urlencode($cursor))
        ->assertUnprocessable()->assertJsonPath('code', 'invalid_cursor');

    assertMatchesContract($response, 'get', $path);
    $this->getJson("/api/v1$path?cursor=nonsense")->assertUnprocessable();
    $this->getJson("/api/v1$path?cursor[]=a")->assertUnprocessable();
})->with([
    'places, bad identifier' => ['/places', ['id' => 'a']],
    'meals, bad identifier' => ['/meals', ['eaten_at' => '2026-12-01 12:00:00', 'id' => ['a']]],
    'meals, impossible year' => ['/meals', ['eaten_at' => '0000-12-01 12:00:00', 'id' => '01940000-0000-7000-8000-000000000000']],
    'photos, impossible year' => ['/crews/current/photos', [
        'meals.eaten_at' => '0000-12-01 12:00:00', 'photos.id' => '01940000-0000-7000-8000-000000000000',
    ]],
]);
