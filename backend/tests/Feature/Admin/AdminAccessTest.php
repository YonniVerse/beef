<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use Laravel\Sanctum\Sanctum;

it('requires an admin session on every admin page', function (string $url): void {
    $this->get($url)->assertRedirect('/admin/login');

    $user = User::factory()->create();
    $this->actingAs($user, 'web')->get($url)->assertRedirect('/admin/login');

    Sanctum::actingAs($user);
    $this->get($url)->assertRedirect('/admin/login');
})->with(['/admin/cards', '/admin/places', '/admin/community', '/admin/accounts', '/admin/crews']);

it('checks the allowlist again after a session was opened', function (): void {
    $admin = User::factory()->create(['email' => 'admin@example.com']);
    config(['admin.emails' => [$admin->email]]);

    $this->actingAs($admin, 'web')->get('/admin/cards')->assertOk();

    config(['admin.emails' => []]);

    $this->get('/admin/cards')->assertRedirect('/admin/login');
});

it('adds private admin headers', function (): void {
    $response = $this->get('/admin/login');

    $response
        ->assertOk()
        ->assertHeader('X-Robots-Tag', 'noindex, nofollow, noarchive')
        ->assertHeader('X-Content-Type-Options', 'nosniff');
    expect($response->headers->get('Content-Security-Policy'))
        ->toContain("frame-ancestors 'none'")
        ->toContain("base-uri 'none'")
        ->toContain("form-action 'self'")
        ->toContain("object-src 'none'")
        ->toContain('connect-src \'self\' https://accounts.google.com/gsi/')
        ->toContain('img-src \'self\' data: blob: https://res.cloudinary.com;')
        ->toContain('style-src \'self\' \'unsafe-inline\' https://accounts.google.com/gsi/style');
});
