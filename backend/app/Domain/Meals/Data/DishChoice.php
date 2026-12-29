<?php

declare(strict_types=1);

namespace App\Domain\Meals\Data;

/**
 * Plat choisi par une personne. Sans taille ni prix, ceux de la carte sont copiés. `sharedWith` : qui d'autre a mangé dans la
 * même assiette ; vide, personne ; nul, l'application ne sait pas le dire et le partage ne change pas.
 */
final readonly class DishChoice
{
    /** @param list<string>|null $sharedWith */
    public function __construct(
        public string $menuItemId,
        public ?string $sizeLabel = null,
        public ?int $price = null,
        public ?array $sharedWith = null,
    ) {}
}
