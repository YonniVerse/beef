<?php

declare(strict_types=1);

namespace App\Domain\Goals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class InvalidGoal extends DomainError
{
    public const CODE = 'invalid_goal';

    public const STATUS = 422;
}
