<?php

declare(strict_types=1);

use App\Domain\Places\Data\Outline;

// Deux carrés disjoints de côté 1, en [longitude, latitude].
const WEST_SQUARE = [[[0, 0], [1, 0], [1, 1], [0, 1], [0, 0]]];
const EAST_SQUARE = [[[5, 0], [6, 0], [6, 1], [5, 1], [5, 0]]];

it('contains a position found in any part of a multipolygon', function (float $longitude, bool $isInside): void {
    $outline = new Outline(['type' => 'MultiPolygon', 'coordinates' => [WEST_SQUARE, EAST_SQUARE]]);

    expect($outline->contains(0.5, $longitude))->toBe($isInside);
})->with(['first part' => [0.5, true], 'second part' => [5.5, true], 'between the parts' => [3, false]]);

it('reads a single polygon', function (): void {
    $outline = new Outline(['type' => 'Polygon', 'coordinates' => WEST_SQUARE]);

    expect($outline->contains(0.5, 0.5))->toBeTrue()->and($outline->contains(0.5, 5.5))->toBeFalse();
});
