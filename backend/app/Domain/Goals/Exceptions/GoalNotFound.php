<?php

declare(strict_types=1);

namespace App\Domain\Goals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class GoalNotFound extends DomainError
{
    public const CODE = 'goal_not_found';

    public const STATUS = 404;
}
