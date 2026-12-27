<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NotParticipant extends DomainError
{
    public const CODE = 'not_a_participant';

    public const STATUS = 403;
}
