<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class NotificationNotFound extends DomainError
{
    public const CODE = 'notification_not_found';

    public const STATUS = 404;
}
