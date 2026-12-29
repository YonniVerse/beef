<?php

declare(strict_types=1);

namespace App\Domain\Crews\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class CrewMemberNotFound extends DomainError
{
    public const CODE = 'crew_member_not_found';

    public const STATUS = 404;
}
