<?php

declare(strict_types=1);

namespace App\Domain\Outings\Models;

use Database\Factories\OutingFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Support\Carbon;

/**
 * Sortie prévue. Annulée, elle reste en base pour que les téléphones l'apprennent.
 *
 * @property string $id
 * @property string $crew_id
 * @property string $author_id
 * @property string|null $place_id
 * @property string|null $meal_id
 * @property Carbon $planned_at
 * @property Carbon|null $cancelled_at
 * @property-read Collection<int, OutingAnswer> $answers
 */
#[Fillable(['id', 'crew_id', 'author_id', 'place_id', 'meal_id', 'planned_at', 'cancelled_at'])]
#[UseFactory(OutingFactory::class)]
final class Outing extends Model
{
    /** @use HasFactory<OutingFactory> */
    use HasFactory, HasUuids;

    public const MAXIMUM_UPCOMING = 50;

    protected $attributes = ['place_id' => null, 'meal_id' => null, 'cancelled_at' => null];

    /** Le repas enregistré clôt la sortie. */
    public function isClosed(): bool
    {
        return $this->meal_id !== null;
    }

    /** @return HasMany<OutingAnswer, $this> */
    public function answers(): HasMany
    {
        return $this->hasMany(OutingAnswer::class)->orderBy('user_id');
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['planned_at' => 'datetime', 'cancelled_at' => 'datetime'];
    }
}
