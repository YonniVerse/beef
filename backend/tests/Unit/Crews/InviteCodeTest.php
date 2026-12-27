<?php

declare(strict_types=1);

use App\Domain\Crews\Data\InviteCode;

it('draws eight characters without ambiguous ones', function (): void {
    $codes = array_map(fn (): string => InviteCode::generate(), range(1, 200));

    expect($codes)->each->toMatch('/^[A-HJKMNP-Z2-9]{8}$/')
        ->and(array_unique($codes))->toHaveCount(200);
});

it('reads a code however it was typed', function (): void {
    expect(InviteCode::normalize(' abcd-ef23 '))->toBe('ABCDEF23');
});
