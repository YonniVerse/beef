<?php

declare(strict_types=1);

namespace App\Domain\Orders\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class StopBeforeStart extends DomainError
{
    public const CODE = 'stop_before_start';

    public const STATUS = 422;
}
