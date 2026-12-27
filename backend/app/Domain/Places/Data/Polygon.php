<?php

declare(strict_types=1);

namespace App\Domain\Places\Data;

// Gardé pour la seule migration 0008, fusionnée donc non modifiable.
/** Polygone GeoJSON : un contour puis ses trous, chaque sommet en [longitude, latitude]. */
final readonly class Polygon
{
    private const TOLERANCE = 1e-9;

    /** @param list<list<array{0: int|float, 1: int|float}>> $rings */
    public function __construct(private array $rings) {}

    /** Les bords, trous compris, font partie du polygone. */
    public function contains(float $latitude, float $longitude): bool
    {
        $isInside = false;

        // Règle pair-impair : un trou traversé annule le contour.
        foreach ($this->rings as $ring) {
            for ($i = 1; $i < count($ring); $i++) {
                [$start, $end] = [$ring[$i - 1], $ring[$i]];

                if ($this->isOnSegment($longitude, $latitude, $start, $end)) {
                    return true;
                }

                $isInside = $isInside !== $this->crosses($longitude, $latitude, $start, $end);
            }
        }

        return $isInside;
    }

    /**
     * @param  array{0: int|float, 1: int|float}  $start
     * @param  array{0: int|float, 1: int|float}  $end
     */
    private function isOnSegment(float $x, float $y, array $start, array $end): bool
    {
        $cross = ($end[0] - $start[0]) * ($y - $start[1]) - ($end[1] - $start[1]) * ($x - $start[0]);

        return abs($cross) < self::TOLERANCE
            && $x >= min($start[0], $end[0]) && $x <= max($start[0], $end[0])
            && $y >= min($start[1], $end[1]) && $y <= max($start[1], $end[1]);
    }

    /**
     * Vrai si la demi-droite partant du point vers l'est coupe le segment.
     *
     * @param  array{0: int|float, 1: int|float}  $start
     * @param  array{0: int|float, 1: int|float}  $end
     */
    private function crosses(float $x, float $y, array $start, array $end): bool
    {
        if (($start[1] > $y) === ($end[1] > $y)) {
            return false;
        }

        return $x < $start[0] + ($y - $start[1]) / ($end[1] - $start[1]) * ($end[0] - $start[0]);
    }
}
