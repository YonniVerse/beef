<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Enums;

enum NotificationType: string
{
    case MealToRate = 'meal_to_rate';
    case RatingsRevealed = 'ratings_revealed';
    case OutingProposed = 'outing_proposed';
    case OutingChanged = 'outing_changed';
    case OutingCancelled = 'outing_cancelled';
    case GoalAchieved = 'goal_achieved';
    case MemberJoined = 'member_joined';
    case PhotosAdded = 'photos_added';

    public function topic(): NotificationTopic
    {
        return match ($this) {
            self::MealToRate => NotificationTopic::MealsToRate,
            self::RatingsRevealed => NotificationTopic::RatingsRevealed,
            self::OutingProposed, self::OutingChanged, self::OutingCancelled => NotificationTopic::Outings,
            self::GoalAchieved => NotificationTopic::Goals,
            self::MemberJoined => NotificationTopic::Members,
            self::PhotosAdded => NotificationTopic::Photos,
        };
    }
}
