<?php

declare(strict_types=1);

namespace App\Domain\Orders\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class OrderClosed extends DomainError
{
    public const CODE = 'order_closed';
}
