<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Enums;

/** Ce que la personne peut couper. */
enum NotificationTopic: string
{
    case MealsToRate = 'meals_to_rate';
    case RatingsRevealed = 'ratings_revealed';
    case Outings = 'outings';
    /** Programmé par le téléphone : le serveur garde seulement le réglage. */
    case OutingReminder = 'outing_reminder';
    case Goals = 'goals';
    case Members = 'members';
    case Photos = 'photos';
}
