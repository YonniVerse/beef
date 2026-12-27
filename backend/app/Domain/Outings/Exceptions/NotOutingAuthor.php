<?php

declare(strict_types=1);

namespace App\Domain\Outings\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NotOutingAuthor extends DomainError
{
    public const CODE = 'not_outing_author';

    public const STATUS = 403;
}
