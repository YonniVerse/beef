<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NoDishes extends DomainError
{
    public const CODE = 'no_dishes';

    public const STATUS = 422;
}
