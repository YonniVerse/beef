<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MealInFuture extends DomainError
{
    public const CODE = 'meal_in_future';

    public const STATUS = 422;
}
