<?php

declare(strict_types=1);

namespace App\Domain\Orders\Enums;

enum OrderMode: string
{
    case Takeaway = 'takeaway';
    case Delivery = 'delivery';
}
