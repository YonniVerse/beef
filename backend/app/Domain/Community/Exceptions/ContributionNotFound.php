<?php

declare(strict_types=1);

namespace App\Domain\Community\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class ContributionNotFound extends DomainError
{
    public const CODE = 'contribution_not_found';

    public const STATUS = 404;
}
