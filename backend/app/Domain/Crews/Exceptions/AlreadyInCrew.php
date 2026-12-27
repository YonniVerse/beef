<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class AlreadyInCrew extends DomainError
{
    public const CODE = 'already_in_crew';

    public const STATUS = 409;
}
