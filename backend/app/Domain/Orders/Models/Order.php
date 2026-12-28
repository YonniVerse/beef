<?php

declare(strict_types=1);

namespace App\Domain\Orders\Models;

use App\Domain\Orders\Enums\OrderMode;
use App\Domain\Orders\Exceptions\OrderInFuture;
use App\Domain\Orders\Exceptions\StopBeforeStart;
use Carbon\CarbonInterface;
use Database\Factories\OrderFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\Carbon;

/**
 * @property string $id
 * @property string $crew_id
 * @property string $place_id
 * @property string $author_id
 * @property string|null $meal_id
 * @property OrderMode $mode
 * @property Carbon $started_at
 * @property bool $is_stopped
 * @property Carbon|null $stopped_at
 */
#[Fillable(['id', 'crew_id', 'place_id', 'author_id', 'meal_id', 'mode', 'started_at', 'is_stopped', 'stopped_at'])]
#[UseFactory(OrderFactory::class)]
final class Order extends Model
{
    /** @use HasFactory<OrderFactory> */
    use HasFactory, HasUuids;

    protected $attributes = ['meal_id' => null, 'is_stopped' => false, 'stopped_at' => null];

    private const CLOCK_TOLERANCE_MINUTES = 5;

    public static function checkTime(CarbonInterface $time): void
    {
        if ($time->gt(now()->addMinutes(self::CLOCK_TOLERANCE_MINUTES))) {
            throw new OrderInFuture;
        }
    }

    public static function checkInterval(CarbonInterface $startedAt, ?CarbonInterface $stoppedAt): void
    {
        if ($stoppedAt?->lt($startedAt)) {
            throw new StopBeforeStart;
        }
    }

    public function isOpen(): bool
    {
        return $this->meal_id === null;
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'started_at' => 'datetime', 'mode' => OrderMode::class,
            'is_stopped' => 'boolean',
            'stopped_at' => 'datetime',
        ];
    }
}
