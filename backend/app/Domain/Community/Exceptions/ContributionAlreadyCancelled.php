<?php

declare(strict_types=1);

namespace App\Domain\Community\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class ContributionAlreadyCancelled extends DomainError
{
    public const CODE = 'contribution_already_cancelled';

    public const STATUS = 409;
}
