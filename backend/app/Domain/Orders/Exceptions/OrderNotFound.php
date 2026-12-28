<?php

declare(strict_types=1);

namespace App\Domain\Orders\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class OrderNotFound extends DomainError
{
    public const CODE = 'order_not_found';

    public const STATUS = 404;
}
