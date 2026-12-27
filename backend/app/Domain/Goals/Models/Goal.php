<?php

declare(strict_types=1);

namespace App\Domain\Goals\Models;

use App\Domain\Goals\Enums\GoalPeriod;
use App\Domain\Goals\Enums\GoalType;
use Database\Factories\GoalFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\Carbon;

/**
 * Objectif de la bande. Retiré, il reste en base pour qu'un envoi rejoué ne le ressuscite pas.
 *
 * @property string $id
 * @property string $crew_id
 * @property GoalType $type
 * @property int|null $target
 * @property GoalPeriod|null $period
 * @property bool $is_whole_crew_required
 * @property string|null $place_id
 * @property Carbon|null $removed_at
 */
#[Fillable(['id', 'crew_id', 'type', 'target', 'period', 'is_whole_crew_required', 'place_id', 'removed_at'])]
#[UseFactory(GoalFactory::class)]
final class Goal extends Model
{
    /** @use HasFactory<GoalFactory> */
    use HasFactory, HasUuids;

    public const MAXIMUM_ACTIVE = 20;

    protected $attributes = [
        'target' => null, 'period' => null, 'is_whole_crew_required' => false, 'place_id' => null, 'removed_at' => null,
    ];

    /** Chaque type a ses champs, et seulement les siens. */
    public function isConsistent(): bool
    {
        return match ($this->type) {
            GoalType::OutingCount => $this->target !== null && $this->period !== null && $this->place_id === null,
            GoalType::PlaceCard => $this->place_id !== null && $this->target === null && $this->period === null
                && ! $this->is_whole_crew_required,
        };
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'type' => GoalType::class, 'period' => GoalPeriod::class,
            'is_whole_crew_required' => 'boolean', 'removed_at' => 'datetime',
        ];
    }
}
