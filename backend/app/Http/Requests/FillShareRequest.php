<?php

declare(strict_types=1);

namespace App\Http\Requests;

use App\Domain\Meals\Data\DishChoice;
use Illuminate\Foundation\Http\FormRequest;

final class FillShareRequest extends FormRequest
{
    /** @return array<string, list<mixed>> */
    public function rules(): array
    {
        return [
            'userId' => ['nullable', 'uuid'],
            ...DishChoices::rules(),
            'dishes' => ['present', 'array', 'list', 'max:100'],
        ];
    }

    public function eaterId(string $senderId): string
    {
        return $this->filled('userId') ? $this->string('userId')->lower()->toString() : $senderId;
    }

    /** @return list<DishChoice> */
    public function dishes(): array
    {
        /** @var list<array{menuItemId: string, sizeLabel?: ?string, price?: ?int, sharedWith?: ?list<string>}> $dishes */
        $dishes = $this->validated('dishes');

        return DishChoices::from($dishes);
    }
}
