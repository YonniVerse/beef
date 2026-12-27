<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use App\Domain\Menu\Data\DishFields;
use Carbon\CarbonImmutable;
use Illuminate\Validation\Rule;

final class RecordMealRequest extends MealExtrasRequest
{
    // ISO 8601 avec fuseau, avec ou sans millisecondes.
    public const DATE_FORMATS = 'date_format:Y-m-d\TH:i:sP,Y-m-d\TH:i:sp,Y-m-d\TH:i:s.vP,Y-m-d\TH:i:s.vp';

    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'id' => ['required', 'uuid:7'],
            'placeId' => ['bail', 'required', 'uuid', 'exists:places,id'],
            'eatenAt' => ['required', self::DATE_FORMATS, 'after_or_equal:2000-01-01'],
            'mode' => ['required', Rule::enum(MealMode::class)],
            'proofType' => ['required', Rule::enum(ProofType::class)],
            'participantIds' => ['required', 'array', 'max:50'],
            'participantIds.*' => ['required', 'uuid', 'distinct:ignore_case'],
            'dishes' => ['required', 'array', 'max:100'],
            'dishes.*.menuItemId' => ['required', 'uuid', 'distinct:ignore_case'],
            'dishes.*.sizeLabel' => DishFields::SIZE_LABEL,
            'dishes.*.price' => ['nullable', 'integer:strict', 'between:0,100000000'],
            'dishes.*.eaterIds' => ['required', 'array', 'max:50'],
            'dishes.*.eaterIds.*' => ['required', 'uuid'],
            ...self::EXTRAS_RULES,
        ];
    }

    public function meal(): NewMeal
    {
        /** @var list<string> $participantIds */
        $participantIds = $this->validated('participantIds');
        /** @var list<array{menuItemId: string, sizeLabel?: ?string, price?: ?int, eaterIds: list<string>}> $dishes */
        $dishes = $this->validated('dishes');

        return new NewMeal(
            id: $this->string('id')->lower()->toString(),
            placeId: $this->string('placeId')->lower()->toString(),
            eatenAt: CarbonImmutable::parse($this->string('eatenAt')->toString()),
            mode: MealMode::from($this->string('mode')->toString()),
            proofType: ProofType::from($this->string('proofType')->toString()),
            participantIds: array_map(strtolower(...), $participantIds),
            dishes: array_map(fn (array $dish): array => [
                'menuItemId' => strtolower($dish['menuItemId']),
                'sizeLabel' => DishFields::text($dish['sizeLabel'] ?? null),
                'price' => $dish['price'] ?? null,
                'eaterIds' => array_values(array_unique(array_map(strtolower(...), $dish['eaterIds']))),
            ], $dishes),
            extras: $this->extras(),
        );
    }
}
