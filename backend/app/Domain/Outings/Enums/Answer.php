<?php

declare(strict_types=1);

namespace App\Domain\Outings\Enums;

enum Answer: string
{
    case Present = 'present';
    case Absent = 'absent';
    case Maybe = 'maybe';
}
