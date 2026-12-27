<?php

declare(strict_types=1);

namespace App\Domain\Meals\Models;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Database\Factories\MealFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsToMany;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Support\Carbon;

/**
 * @property string $id
 * @property string $crew_id
 * @property string $place_id
 * @property string $author_id
 * @property Carbon $eaten_at
 * @property MealMode $mode
 * @property ProofType $proof_type
 * @property bool $is_whole_crew toute la bande du moment était là
 * @property int|null $wait_minutes
 * @property int|null $packaging_fee
 * @property int|null $delivery_fee
 * @property string|null $eaten_at_place_id où un repas pris hors place a été mangé
 * @property Carbon $created_at
 * @property-read Collection<int, User> $participants
 * @property-read Collection<int, MealDish> $dishes
 * @property-read Collection<int, MealDishEater> $eatings
 * @property-read Collection<int, Rating> $ratings
 * @property-read Collection<int, Photo> $photos
 */
#[Fillable(['id', 'crew_id', 'place_id', 'author_id', 'eaten_at', 'mode', 'proof_type', 'is_whole_crew', 'wait_minutes', 'packaging_fee', 'delivery_fee', 'eaten_at_place_id'])]
#[UseFactory(MealFactory::class)]
final class Meal extends Model
{
    /** @use HasFactory<MealFactory> */
    use HasFactory, HasUuids;

    public const SEALED_HOURS = 48;

    /** Échéance comptée depuis la réception par le serveur : la date saisie ne la déplace pas. */
    public function revealsAt(): Carbon
    {
        return $this->created_at->copy()->addHours(self::SEALED_HOURS);
    }

    public function isRevealed(): bool
    {
        return $this->ratings->count() >= $this->participants->count() || $this->revealsAt()->lte(now());
    }

    /** @return Collection<int, Rating> */
    public function ratingsVisibleTo(string $userId): Collection
    {
        // Noter pour voir : présent au repas sans avoir noté, on ne voit rien, même après l'échéance.
        $isStillToRate = $this->participants->contains($userId) && ! $this->ratings->contains('user_id', $userId);

        return $this->isRevealed() && ! $isStillToRate
            ? $this->ratings
            : $this->ratings->where('user_id', $userId)->values();
    }

    /** @return BelongsToMany<User, $this> */
    public function participants(): BelongsToMany
    {
        return $this->belongsToMany(User::class, 'meal_participants')->orderBy('users.id');
    }

    /** @return HasMany<MealDish, $this> */
    public function dishes(): HasMany
    {
        return $this->hasMany(MealDish::class)->orderBy('menu_item_id');
    }

    /** @return HasMany<MealDishEater, $this> */
    public function eatings(): HasMany
    {
        return $this->hasMany(MealDishEater::class)->orderBy('menu_item_id')->orderBy('user_id');
    }

    /** @return HasMany<Rating, $this> */
    public function ratings(): HasMany
    {
        return $this->hasMany(Rating::class)->orderBy('user_id');
    }

    /** @return HasMany<Photo, $this> */
    public function photos(): HasMany
    {
        return $this->hasMany(Photo::class)->orderBy('id');
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'eaten_at' => 'datetime', 'mode' => MealMode::class, 'proof_type' => ProofType::class, 'is_whole_crew' => 'boolean',
        ];
    }
}
