<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MealNotFound extends DomainError
{
    public const CODE = 'meal_not_found';

    public const STATUS = 404;
}
