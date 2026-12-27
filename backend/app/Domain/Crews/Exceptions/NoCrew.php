<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NoCrew extends DomainError
{
    public const CODE = 'no_crew';

    public const STATUS = 404;
}
