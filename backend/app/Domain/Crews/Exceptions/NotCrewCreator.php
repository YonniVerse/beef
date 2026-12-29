<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NotCrewCreator extends DomainError
{
    public const CODE = 'not_crew_creator';

    public const STATUS = 403;
}
