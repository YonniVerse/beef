<?php

declare(strict_types=1);

namespace App\Domain\Places\Data;

// Gardé pour la seule migration 0008, fusionnée donc non modifiable.
/**
 * Contour GeoJSON d'un quartier, d'un seul tenant ou en plusieurs morceaux.
 *
 * @phpstan-type Rings list<list<array{0: int|float, 1: int|float}>>
 * @phpstan-type Geometry array{type: 'Polygon', coordinates: Rings}|array{type: 'MultiPolygon', coordinates: list<Rings>}
 */
final readonly class Outline
{
    /** @param Geometry $geometry */
    public function __construct(private array $geometry) {}

    public function contains(float $latitude, float $longitude): bool
    {
        $parts = $this->geometry['type'] === 'MultiPolygon'
            ? $this->geometry['coordinates']
            : [$this->geometry['coordinates']];

        return array_any($parts, fn (array $rings): bool => (new Polygon($rings))->contains($latitude, $longitude));
    }
}
