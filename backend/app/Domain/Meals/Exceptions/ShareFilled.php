<?php

declare(strict_types=1);

namespace App\Domain\Meals\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class ShareFilled extends DomainError
{
    public const CODE = 'share_filled';

    public const STATUS = 409;
}
