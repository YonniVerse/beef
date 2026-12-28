<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use Illuminate\Support\Facades\Route;
use Illuminate\Support\Str;

use function Pest\Laravel\actingAs;
use function Pest\Laravel\getJson;
use function Pest\Laravel\patchJson;
use function Pest\Laravel\postJson;

it('limits writes per minute, route by route', function (): void {
    actingAs(User::factory()->create(), 'sanctum');

    for ($attempt = 1; $attempt <= 30; $attempt++) {
        postJson('/api/v1/places')->assertUnprocessable();
    }

    postJson('/api/v1/places')->assertTooManyRequests()
        ->assertHeader('Retry-After')->assertJsonPath('code', 'too_many_attempts');
    postJson('/api/v1/meals')->assertUnprocessable();
});

it('limits writes per day', function (): void {
    actingAs(User::factory()->create(), 'sanctum');

    for ($attempt = 1; $attempt <= 200; $attempt++) {
        if ($attempt % 30 === 0) {
            $this->travel(61)->seconds();
        }
        postJson('/api/v1/places')->assertUnprocessable();
    }

    $this->travel(61)->seconds();
    postJson('/api/v1/places')->assertTooManyRequests();
    $this->travel(1)->days();
    postJson('/api/v1/places')->assertUnprocessable();
});

it('counts attempts separately for each account', function (): void {
    actingAs(User::factory()->create(), 'sanctum');
    for ($attempt = 1; $attempt <= 31; $attempt++) {
        patchJson('/api/v1/places/'.Str::uuid7());
    }
    patchJson('/api/v1/places/'.Str::uuid7())->assertTooManyRequests();

    actingAs(User::factory()->create(), 'sanctum');
    expect(patchJson('/api/v1/places/'.Str::uuid7())->status())->not->toBe(429);
});

it('limits reads', function (): void {
    actingAs(User::factory()->create(), 'sanctum');

    for ($attempt = 1; $attempt <= 120; $attempt++) {
        getJson('/api/v1/crews/current')->assertNotFound();
    }

    getJson('/api/v1/crews/current')->assertTooManyRequests();
});

it('leaves no write route without its own limit', function (): void {
    $unprotected = collect(Route::getRoutes()->getRoutes())
        ->filter(fn ($route): bool => str_starts_with($route->uri(), 'api/v1')
            && array_intersect($route->methods(), ['POST', 'PUT', 'PATCH']) !== []
            && ! collect($route->gatherMiddleware())->contains(
                fn (string $name): bool => str_starts_with($name, 'throttle:') && $name !== 'throttle:account',
            ))
        ->map(fn ($route): string => $route->uri())->values()->all();

    expect($unprotected)->toBe([]);
});

it('limits every change of a meal like the other writes', function (string $method, string $path): void {
    $route = collect(Route::getRoutes()->getRoutes())
        ->first(fn ($route): bool => $route->uri() === "api/v1/meals/{meal}$path" && in_array($method, $route->methods(), true));

    expect($route->gatherMiddleware())->toContain('throttle:write');
})->with([['PATCH', ''], ['DELETE', ''], ['PUT', '/dishes'], ['PUT', '/participation'], ['DELETE', '/participation'], ['PUT', '/rating']]);

it('ignores a forged address when limiting sign in', function (): void {
    for ($attempt = 1; $attempt <= 10; $attempt++) {
        postJson('/api/v1/auth/google', [], ['X-Forwarded-For' => "10.9.8.$attempt, 203.0.113.7"])->assertUnprocessable();
    }

    postJson('/api/v1/auth/google', [], ['X-Forwarded-For' => '10.9.8.99, 203.0.113.7'])->assertTooManyRequests();
    postJson('/api/v1/auth/google', [], ['X-Forwarded-For' => '203.0.113.8'])->assertUnprocessable();
});
