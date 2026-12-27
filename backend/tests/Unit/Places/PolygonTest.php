<?php

declare(strict_types=1);

use App\Domain\Places\Data\Polygon;

// Carré de 0 à 10 percé d'un trou de 4 à 6, en [longitude, latitude].
function squareWithHole(): Polygon
{
    return new Polygon([
        [[0, 0], [10, 0], [10, 10], [0, 10], [0, 0]],
        [[4, 4], [6, 4], [6, 6], [4, 6], [4, 4]],
    ]);
}

it('tells whether a position is inside', function (float $latitude, float $longitude, bool $isInside): void {
    expect(squareWithHole()->contains($latitude, $longitude))->toBe($isInside);
})->with([
    'inside' => [2, 2, true],
    'outside' => [2, 12, false],
    'level with a vertex, outside' => [10, 12, false],
    'level with the hole' => [5, 2, true],
    'on an edge' => [0, 5, true],
    'on a vertex' => [10, 10, true],
    'in the hole' => [5, 5, false],
    'on the hole edge' => [4, 5, true],
]);

it('reads longitude before latitude, as GeoJSON does', function (): void {
    $triangle = new Polygon([[[49, -13], [50, -13], [49, -12], [49, -13]]]);

    expect($triangle->contains(-12.8, 49.2))->toBeTrue()->and($triangle->contains(49.2, -12.8))->toBeFalse();
});
