<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class CrewIdTaken extends DomainError
{
    public const CODE = 'crew_id_taken';

    public const STATUS = 409;
}
