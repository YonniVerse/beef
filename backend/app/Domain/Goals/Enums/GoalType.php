<?php

declare(strict_types=1);

namespace App\Domain\Goals\Enums;

enum GoalType: string
{
    case OutingCount = 'outing_count';
    case PlaceCard = 'place_card';
}
