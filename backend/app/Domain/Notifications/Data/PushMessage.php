<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Data;

use App\Domain\Notifications\Enums\NotificationType;

/** Passe par un service tiers : un type et un identifiant, le téléphone lit le reste sur notre serveur. */
final readonly class PushMessage
{
    public function __construct(
        public string $installationId,
        public NotificationType $type,
        public string $notificationId,
    ) {}
}
