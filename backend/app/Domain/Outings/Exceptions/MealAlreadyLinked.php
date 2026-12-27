<?php

declare(strict_types=1);

namespace App\Domain\Outings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class MealAlreadyLinked extends DomainError
{
    public const CODE = 'meal_already_linked';

    public const STATUS = 409;
}
