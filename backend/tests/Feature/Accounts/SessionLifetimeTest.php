<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use Illuminate\Support\Facades\Auth;

use function Pest\Laravel\getJson;

function readWith(string $token): int
{
    Auth::forgetGuards();

    return getJson('/api/v1/places', ['Authorization' => "Bearer $token"])->status();
}

it('closes a session left unused for 90 days', function (): void {
    $token = User::factory()->create()->createToken('android')->plainTextToken;

    $this->travel(91)->days();

    expect(readWith($token))->toBe(401);
});

it('keeps an old session open while it is used', function (): void {
    $token = User::factory()->create()->createToken('android')->plainTextToken;

    foreach (range(1, 3) as $visit) {
        $this->travel(80)->days();
        expect(readWith($token))->toBe(200);
    }

    $this->travel(91)->days();
    expect(readWith($token))->toBe(401);
});
