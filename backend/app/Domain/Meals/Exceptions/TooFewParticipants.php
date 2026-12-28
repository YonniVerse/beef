<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class TooFewParticipants extends DomainError
{
    public const CODE = 'too_few_participants';

    public const STATUS = 409;
}
