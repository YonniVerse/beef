<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Data;

final readonly class GoogleIdentity
{
    public function __construct(
        public string $googleId,
        public string $email,
        public string $name,
        public ?string $avatarUrl,
        public bool $isEmailVerified = true,
    ) {}
}
