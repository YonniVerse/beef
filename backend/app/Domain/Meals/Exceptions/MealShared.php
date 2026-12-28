<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MealShared extends DomainError
{
    public const CODE = 'meal_shared';

    public const STATUS = 409;
}
