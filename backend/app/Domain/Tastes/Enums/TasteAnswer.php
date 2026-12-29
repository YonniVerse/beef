<?php

declare(strict_types=1);

namespace App\Domain\Tastes\Enums;

/** Sans réponse, il n'y a pas de ligne : la raison d'un « jamais » n'est jamais demandée. */
enum TasteAnswer: string
{
    case Love = 'love';
    case Meh = 'meh';
    case Never = 'never';
}
