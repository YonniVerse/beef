<?php

declare(strict_types=1);

namespace App\Domain\Goals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class GoalLimitReached extends DomainError
{
    public const CODE = 'goal_limit_reached';

    public const STATUS = 409;
}
