<?php

declare(strict_types=1);

namespace App\Domain\Places\Models;

use App\Domain\Crews\Models\CrewMember;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Enums\PlaceType;
use App\Domain\Places\Exceptions\PlaceIsSpot;
use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Shared\NameKey;
use Database\Factories\PlaceFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Hidden;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Builder;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

/**
 * @property string $id
 * @property string $city_id
 * @property string|null $author_id
 * @property string|null $author_key
 * @property string|null $osm_id
 * @property string $name
 * @property string|null $address
 * @property PlaceType $type
 * @property list<string> $aliases autres noms, pour la recherche
 * @property float $latitude
 * @property float $longitude
 * @property string|null $phone
 * @property string|null $opening_hours
 * @property bool $is_closed
 * @property string|null $photo_public_id
 * @property int|null $photo_version
 * @property string|null $photo_format
 * @property string|null $photo_credit
 * @property bool $is_from_community
 * @property bool $is_verified
 * @property bool $is_hidden
 * @property bool $is_pending
 */
// `district_id` n'existe plus en base : la migration 0008 l'écrit encore sur une base neuve.
#[Fillable(['id', 'city_id', 'district_id', 'author_id', 'author_key', 'name', 'address', 'type', 'aliases', 'latitude', 'longitude', 'phone', 'opening_hours', 'is_closed', 'photo_public_id', 'photo_version', 'photo_format', 'photo_credit', 'is_from_community', 'is_verified', 'is_hidden', 'is_pending'])]
#[Hidden(['author_id', 'author_key'])]
#[UseFactory(PlaceFactory::class)]
final class Place extends Model
{
    /** @use HasFactory<PlaceFactory> */
    use HasFactory, HasUuids;

    protected $attributes = [
        'address' => null, 'aliases' => '[]', 'is_closed' => false, 'is_from_community' => false,
        'is_verified' => false, 'is_hidden' => false, 'is_pending' => false,
    ];

    /** @return HasMany<MenuItem, $this> */
    public function menuItems(): HasMany
    {
        return $this->hasMany(MenuItem::class);
    }

    /**
     * Un lieu en attente n'est visible que par la bande de son auteur, et par celle qui y a déjà un repas.
     *
     * @param  Builder<self>  $query
     */
    public function scopeAccessibleToCrew(Builder $query, ?string $crewId): void
    {
        $query->where(function (Builder $visible) use ($crewId): void {
            $visible->where('is_pending', false);
            if ($crewId !== null) {
                $visible->orWhereIn('author_id', CrewMember::query()->select('user_id')->where('crew_id', $crewId))
                    ->orWhereIn('id', DB::table('meals')->select('place_id')->where('crew_id', $crewId));
            }
        });
    }

    public static function lockAccessible(string $placeId, ?string $crewId): self
    {
        $place = Str::isUuid($placeId) ? self::query()->accessibleToCrew($crewId)->lockForUpdate()->find($placeId) : null;

        return $place ?? throw new PlaceNotFound;
    }

    /** À appeler dans une transaction : le verrou empêche le lieu de devenir un simple endroit avant l'écriture. */
    public static function lockEateryForCrew(string $placeId, ?string $crewId): void
    {
        self::lockAccessible($placeId, $crewId)->checkServesFood();
    }

    public function checkServesFood(): void
    {
        if (! $this->type->servesFood()) {
            throw new PlaceIsSpot;
        }
    }

    public function isNamed(string $name): bool
    {
        return in_array(NameKey::of($name), array_map(NameKey::of(...), [$this->name, ...$this->aliases]), true);
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'type' => PlaceType::class, 'aliases' => 'array', 'latitude' => 'float', 'longitude' => 'float',
            'is_closed' => 'boolean', 'photo_version' => 'integer', 'is_from_community' => 'boolean',
            'is_verified' => 'boolean', 'is_hidden' => 'boolean', 'is_pending' => 'boolean',
        ];
    }
}
