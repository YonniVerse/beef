<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Data;

use App\Domain\Accounts\Models\User;

/** Le compte et ses chiffres dans la bande actuelle. */
final readonly class Profile
{
    /** @param list<string> $mutedTopics */
    public function __construct(
        public User $user,
        public int $mealCount,
        public int $dishCount,
        public int $photoCount,
        public array $mutedTopics,
    ) {}
}
