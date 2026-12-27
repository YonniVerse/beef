<?php

declare(strict_types=1);

namespace App\Domain\Menu\Actions;

use App\Domain\Menu\Data\MenuCard;
use App\Domain\Places\Actions\FindNamedPlaceNearby;
use App\Domain\Places\Models\Place;

/** Retrouve le lieu d'une carte par son identifiant OpenStreetMap, sinon par son nom près de sa position. */
final class FindCardPlace
{
    private const RADIUS_KM = 0.1;

    public function __construct(private readonly FindNamedPlaceNearby $findNamedPlaceNearby) {}

    public function handle(MenuCard $card): ?Place
    {
        if ($card->osmId !== null) {
            return Place::where('osm_id', $card->osmId)->first();
        }

        return $card->latitude === null || $card->longitude === null ? null
            : $this->findNamedPlaceNearby->handle($card->placeName, $card->latitude, $card->longitude, self::RADIUS_KM);
    }
}
