<?php

declare(strict_types=1);

namespace App\Domain\Meals\Data;

/** Plat choisi par une personne. Sans taille ni prix, ceux de la carte sont copiés. */
final readonly class DishChoice
{
    public function __construct(
        public string $menuItemId,
        public ?string $sizeLabel = null,
        public ?int $price = null,
    ) {}
}
