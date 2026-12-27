<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Models;

use App\Domain\Notifications\Enums\NotificationType;
use Database\Factories\NotificationFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\Carbon;

/**
 * @property string $id
 * @property string $user_id destinataire
 * @property string $crew_id
 * @property string|null $actor_id nul pour un objectif, ou quand plusieurs personnes sont à l'origine
 * @property NotificationType $type
 * @property string $subject_id
 * @property Carbon $occurred_at
 * @property Carbon|null $read_at
 */
#[Fillable(['user_id', 'crew_id', 'actor_id', 'type', 'subject_id', 'occurred_at', 'read_at'])]
#[UseFactory(NotificationFactory::class)]
final class Notification extends Model
{
    /** @use HasFactory<NotificationFactory> */
    use HasFactory, HasUuids;

    public const RETENTION_DAYS = 90;

    public $timestamps = false;

    protected $attributes = ['read_at' => null];

    public static function oldestKept(): Carbon
    {
        return now()->subDays(self::RETENTION_DAYS);
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['type' => NotificationType::class, 'occurred_at' => 'datetime', 'read_at' => 'datetime'];
    }
}
