<?php

declare(strict_types=1);

namespace App\Domain\Community\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class ContributionConflict extends DomainError
{
    public const CODE = 'contribution_conflict';

    public const STATUS = 409;
}
