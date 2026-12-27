<?php

declare(strict_types=1);

namespace App\Domain\Meals\Data;

use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use Carbon\CarbonImmutable;

final readonly class NewMeal
{
    /**
     * @param  list<string>  $participantIds
     * @param  list<array{name: string, price: int}>  $dishes
     */
    public function __construct(
        public string $id,
        public string $placeId,
        public CarbonImmutable $eatenAt,
        public MealMode $mode,
        public ProofType $proofType,
        public array $participantIds,
        public array $dishes,
    ) {}
}
