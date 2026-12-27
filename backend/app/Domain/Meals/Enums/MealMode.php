<?php

declare(strict_types=1);

namespace App\Domain\Meals\Enums;

use App\Domain\Meals\Exceptions\InvalidExtras;

enum MealMode: string
{
    case OnSite = 'on_site';
    case Takeaway = 'takeaway';
    case Delivery = 'delivery';

    public function allows(ProofType $proof): bool
    {
        // Une livraison arrive souvent à un domicile : aucune position, même tirée d'une photo.
        return $this !== self::Delivery || $proof === ProofType::Photo;
    }

    /** @return list<string> */
    public function ratingCriteria(): array
    {
        $common = ['quantity', 'price'];

        return match ($this) {
            self::OnSite => [...$common, 'ambiance', 'welcome'],
            self::Takeaway, self::Delivery => [...$common, 'service'],
        };
    }

    /** @param array<string, int|string|null> $extras attente, frais et endroit, sous leur nom en base */
    public function checkExtras(array $extras): void
    {
        $allowed = match ($this) {
            self::OnSite => [],
            self::Takeaway => ['wait_minutes', 'packaging_fee', 'eaten_at_place_id'],
            self::Delivery => ['wait_minutes', 'packaging_fee', 'delivery_fee', 'eaten_at_place_id'],
        };
        $given = array_keys(array_filter($extras, fn (int|string|null $value): bool => $value !== null));

        if (array_diff($given, $allowed) !== []) {
            throw new InvalidExtras;
        }
    }
}
