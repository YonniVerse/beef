<?php

declare(strict_types=1);

namespace App\Domain\Meals\Enums;

enum ProofType: string
{
    case Position = 'position';
    case PhotoPosition = 'photo_position';
    case Photo = 'photo';
}
