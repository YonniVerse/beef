<?php

declare(strict_types=1);

use Illuminate\Support\Facades\DB;

it('runs its tests against the dedicated PostgreSQL database', function (): void {
    expect(DB::connection()->getDriverName())->toBe('pgsql')
        ->and(DB::connection()->getDatabaseName())->toBe('beef_test');
});

it('answers the health check used by the host', function (): void {
    $this->get('/up')->assertOk();
});

it('returns errors as JSON even without an Accept header', function (): void {
    $this->get('/api/v1/unknown')->assertNotFound()->assertHeader('Content-Type', 'application/json');
});
