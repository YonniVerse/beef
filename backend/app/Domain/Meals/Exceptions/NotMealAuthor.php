<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NotMealAuthor extends DomainError
{
    public const CODE = 'not_meal_author';

    public const STATUS = 403;
}
