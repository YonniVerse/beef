<?php

declare(strict_types=1);

namespace App\Domain\Places\Models;

use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Enums\PlaceType;
use App\Domain\Places\Exceptions\PlaceIsSpot;
use App\Domain\Shared\NameKey;
use Database\Factories\PlaceFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Hidden;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\HasMany;

/**
 * @property string $id
 * @property string $city_id
 * @property string|null $author_id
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
 */
// `district_id` n'existe plus en base : la migration 0008 l'écrit encore sur une base neuve.
#[Fillable(['id', 'city_id', 'district_id', 'author_id', 'name', 'address', 'type', 'aliases', 'latitude', 'longitude', 'phone', 'opening_hours', 'is_closed', 'photo_public_id', 'photo_version', 'photo_format', 'photo_credit'])]
#[Hidden(['author_id'])]
#[UseFactory(PlaceFactory::class)]
final class Place extends Model
{
    /** @use HasFactory<PlaceFactory> */
    use HasFactory, HasUuids;

    protected $attributes = ['address' => null, 'aliases' => '[]', 'is_closed' => false];

    /** @return HasMany<MenuItem, $this> */
    public function menuItems(): HasMany
    {
        return $this->hasMany(MenuItem::class);
    }

    /** À appeler dans une transaction : le verrou empêche le lieu de devenir un simple endroit avant l'écriture. */
    public static function lockEatery(string $placeId): void
    {
        self::sharedLock()->findOrFail($placeId)->checkServesFood();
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
            'is_closed' => 'boolean', 'photo_version' => 'integer',
        ];
    }
}
