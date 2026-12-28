<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MealRevealed extends DomainError
{
    public const CODE = 'meal_revealed';

    public const STATUS = 409;
}
