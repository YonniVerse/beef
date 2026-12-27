<?php

declare(strict_types=1);

namespace App\Domain\Goals\Data;

use App\Domain\Goals\Models\Goal;

final readonly class GoalProgress
{
    public function __construct(public Goal $goal, public int $count, public int $total) {}

    public function isAchieved(): bool
    {
        // Une carte encore vide n'est pas une carte finie.
        return $this->total > 0 && $this->count >= $this->total;
    }
}
