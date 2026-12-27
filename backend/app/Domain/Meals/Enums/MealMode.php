<?php

declare(strict_types=1);

namespace App\Domain\Meals\Enums;

enum MealMode: string
{
    case OnSite = 'on_site';
    case Delivery = 'delivery';

    public function allows(ProofType $proof): bool
    {
        // Une livraison arrive souvent à un domicile : aucune position, même tirée d'une photo.
        return $this === self::OnSite || $proof === ProofType::Photo;
    }

    /** @return list<string> */
    public function ratingCriteria(): array
    {
        $common = ['taste', 'quantity', 'price'];

        return match ($this) {
            self::OnSite => [...$common, 'ambiance', 'welcome'],
            self::Delivery => [...$common, 'delivery'],
        };
    }
}
