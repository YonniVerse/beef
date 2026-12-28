<?php

declare(strict_types=1);

namespace App\Domain\Orders\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class OrderInFuture extends DomainError
{
    public const CODE = 'order_in_future';

    public const STATUS = 422;
}
