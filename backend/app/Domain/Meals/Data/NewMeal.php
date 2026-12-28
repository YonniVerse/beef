<?php

declare(strict_types=1);

namespace App\Domain\Meals\Data;

use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use Carbon\CarbonImmutable;

final readonly class NewMeal
{
    /**
     * @param  array<string, list<DishChoice>>  $shares  plats par participant, sans plat si la personne les choisira elle-même
     * @param  array<string, int|string|null>  $extras  attente, frais et endroit, sous leur nom en base
     */
    public function __construct(
        public string $id,
        public string $placeId,
        public CarbonImmutable $eatenAt,
        public MealMode $mode,
        public ProofType $proofType,
        public array $shares,
        public array $extras,
        public ?string $orderId = null,
    ) {}

    /** @return list<string> */
    public function participantIds(): array
    {
        return array_keys($this->shares);
    }
}
