<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class CannotRemoveSelf extends DomainError
{
    public const CODE = 'cannot_remove_self';

    public const STATUS = 422;
}
