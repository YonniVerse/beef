<?php

declare(strict_types=1);

namespace App\Domain\Meals\Models;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Meals\Enums\ProofType;
use App\Domain\Meals\Exceptions\MealInFuture;
use App\Domain\Meals\Exceptions\NotParticipant;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Carbon\CarbonImmutable;
use Database\Factories\MealFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsToMany;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Database\Eloquent\Relations\Pivot;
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
 * @property list<string> $member_ids la bande à l'ouverture : après un départ, on ne saurait plus qui manquait
 * @property bool $was_revealed notes déjà révélées quand une ouverture réunie a ajouté des participants
 * @property int|null $wait_minutes
 * @property int|null $packaging_fee
 * @property int|null $delivery_fee
 * @property string|null $eaten_at_place_id où un repas pris hors place a été mangé
 * @property Carbon $created_at
 * @property-read Collection<int, User> $participants
 * @property-read Collection<int, MealDishEater> $eatings
 * @property-read Collection<int, Rating> $ratings
 * @property-read Collection<int, Photo> $photos
 */
#[Fillable(['id', 'crew_id', 'place_id', 'author_id', 'eaten_at', 'mode', 'proof_type', 'is_whole_crew', 'member_ids', 'was_revealed', 'wait_minutes', 'packaging_fee', 'delivery_fee', 'eaten_at_place_id'])]
#[UseFactory(MealFactory::class)]
final class Meal extends Model
{
    /** @use HasFactory<MealFactory> */
    use HasFactory, HasUuids;

    public const SEALED_HOURS = 48;

    public const MINIMUM_PARTICIPANTS = 2;

    private const CLOCK_TOLERANCE_MINUTES = 5;

    public static function checkTime(CarbonImmutable $eatenAt): void
    {
        if ($eatenAt->gt(now()->addMinutes(self::CLOCK_TOLERANCE_MINUTES))) {
            throw new MealInFuture;
        }
    }

    public function checkParticipant(string $userId): void
    {
        if (! $this->participants->contains($userId)) {
            throw new NotParticipant;
        }
    }

    /** @return list<string> */
    public function participantIds(): array
    {
        return array_values($this->participants->map(fn (User $user): string => $user->id)->all());
    }

    /** Échéance comptée depuis la réception par le serveur : la date saisie ne la déplace pas. */
    public function revealsAt(): Carbon
    {
        return $this->created_at->copy()->addHours(self::SEALED_HOURS);
    }

    public function isRevealed(): bool
    {
        return $this->was_revealed || $this->revealsAt()->lte(now())
            || $this->completeRatings()->count() >= $this->participants->count();
    }

    /**
     * Un plat ajouté après la note rend la part incomplète : elle ne compte plus comme notée tant qu'il n'a pas son goût.
     *
     * @return Collection<int, Rating>
     */
    public function completeRatings(): Collection
    {
        return $this->ratings->whereNotIn('user_id', $this->eatings->whereNull('taste')->pluck('user_id'))->values();
    }

    /** @return Collection<int, Rating> */
    public function ratingsVisibleTo(string $userId): Collection
    {
        // Noter pour voir : présent au repas sans avoir noté, on ne voit rien, même après l'échéance.
        $isStillToRate = $this->participants->contains($userId) && ! $this->completeRatings()->contains('user_id', $userId);

        return $this->isRevealed() && ! $isStillToRate
            ? $this->completeRatings()
            : $this->ratings->where('user_id', $userId)->values();
    }

    /** Qui a saisi les plats de cette personne, nul s'il n'y en a pas. Égal à elle-même, sa part est confirmée. */
    public function filledById(string $userId): ?string
    {
        $pivot = $this->participants->firstWhere('id', $userId)?->getRelation('pivot');
        $filledById = $pivot instanceof Pivot ? $pivot->getAttribute('filled_by_id') : null;

        return is_string($filledById) ? $filledById : null;
    }

    /**
     * La version de la personne l'emporte toujours. Après la révélation, elle seule peut encore remplir une part qu'elle n'a
     * jamais confirmée : elle n'a pas pu lire les notes.
     */
    public function acceptsDishes(string $eaterId, string $senderId): bool
    {
        $isConfirmed = $this->filledById($eaterId) === $eaterId;
        $isOwn = $eaterId === $senderId;

        return $this->isRevealed() ? $isOwn && ! $isConfirmed : $isOwn || ! $isConfirmed;
    }

    public function markFilled(string $userId, ?string $filledById): void
    {
        if ($this->filledById($userId) !== $filledById) {
            $this->participants()->updateExistingPivot($userId, ['filled_by_id' => $filledById]);
        }
        $this->unsetRelations();
    }

    /** @return array<string, array{size_label: string|null, price: int|null}> par plat, dans l'ordre des identifiants */
    public function dishesOf(string $userId): array
    {
        $dishes = [];
        foreach ($this->eatings->where('user_id', $userId) as $eating) {
            $dishes[$eating->menu_item_id] = ['size_label' => $eating->size_label, 'price' => $eating->price];
        }
        ksort($dishes);

        return $dishes;
    }

    /** @return list<string> les autres personnes qui ont mangé dans la même assiette, triées ; vide si elle avait la sienne */
    public function companionsOf(string $userId, string $menuItemId): array
    {
        $eatings = $this->eatings->where('menu_item_id', $menuItemId);
        $sharedId = $eatings->firstWhere('user_id', $userId)?->shared_id;

        return $sharedId === null ? [] : array_values($eatings->where('shared_id', $sharedId)
            ->map(fn (MealDishEater $eating): string => $eating->user_id)->reject(fn (string $id): bool => $id === $userId)->sort()->all());
    }

    /** @return list<string> ont saisi des plats, pour elles ou pour un autre, noté ou ajouté une photo */
    public function contributorIds(): array
    {
        $fillerIds = array_filter(array_map($this->filledById(...), $this->participantIds()));
        $raterIds = $this->ratings->map(fn (Rating $rating): string => $rating->user_id)->all();
        $authorIds = $this->photos->map(fn (Photo $photo): string => $photo->author_id)->all();

        return array_values(array_unique([...$fillerIds, ...$raterIds, ...$authorIds]));
    }

    /** À appeler après tout changement de participants. */
    public function refreshWholeCrew(): void
    {
        $this->unsetRelation('participants');
        $this->update(['is_whole_crew' => array_diff($this->member_ids, $this->participantIds()) === []]);
    }

    /** @return BelongsToMany<User, $this> */
    public function participants(): BelongsToMany
    {
        return $this->belongsToMany(User::class, 'meal_participants')->withPivot('filled_by_id')->orderBy('users.id');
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
            'was_revealed' => 'boolean', 'member_ids' => 'array',
        ];
    }
}
