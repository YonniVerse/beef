<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use Carbon\CarbonImmutable;
use Illuminate\Validation\Rule;

final class RecordMealRequest extends MealExtrasRequest
{
    // ISO 8601 avec fuseau, avec ou sans millisecondes.
    public const DATE_FORMATS = 'date_format:Y-m-d\TH:i:sP,Y-m-d\TH:i:sp,Y-m-d\TH:i:s.vP,Y-m-d\TH:i:s.vp';

    public const EATEN_AT_RULES = [self::DATE_FORMATS, 'after_or_equal:2000-01-01'];

    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'id' => ['required', 'uuid:7'],
            'placeId' => ['bail', 'required', 'uuid', 'exists:places,id'],
            'eatenAt' => ['required', ...self::EATEN_AT_RULES],
            'mode' => ['required', Rule::enum(MealMode::class)],
            'proofType' => ['required', Rule::enum(ProofType::class)],
            'orderId' => ['sometimes', 'uuid'],
            'participants' => ['required', 'array', 'list', 'max:50'],
            'participants.*.id' => ['required', 'uuid', 'distinct:ignore_case'],
            ...DishChoices::rules('participants.*.'),
            ...self::EXTRAS_RULES,
        ];
    }

    public function meal(): NewMeal
    {
        /** @var list<array{id: string, dishes?: list<array{menuItemId: string, sizeLabel?: ?string, price?: ?int, sharedWith?: ?list<string>}>}> $participants */
        $participants = $this->validated('participants');
        $shares = [];
        foreach ($participants as $participant) {
            $shares[strtolower($participant['id'])] = DishChoices::from($participant['dishes'] ?? []);
        }

        return new NewMeal(
            id: $this->string('id')->lower()->toString(),
            placeId: $this->string('placeId')->lower()->toString(),
            eatenAt: CarbonImmutable::parse($this->string('eatenAt')->toString()),
            mode: MealMode::from($this->string('mode')->toString()),
            proofType: ProofType::from($this->string('proofType')->toString()),
            shares: $shares,
            extras: $this->extras(),
            orderId: $this->filled('orderId') ? $this->string('orderId')->lower()->toString() : null,
        );
    }
}
