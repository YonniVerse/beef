<?php

declare(strict_types=1);

namespace App\Domain\Places\Models;

use App\Domain\Places\Enums\PlaceType;
use Database\Factories\PlaceFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Hidden;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $city_id
 * @property string|null $author_id
 * @property string|null $osm_id
 * @property string $name
 * @property string|null $address
 * @property PlaceType $type
 * @property float $latitude
 * @property float $longitude
 */
// `district_id` n'existe plus en base : la migration 0008 l'écrit encore sur une base neuve.
#[Fillable(['id', 'city_id', 'district_id', 'author_id', 'name', 'address', 'type', 'latitude', 'longitude'])]
#[Hidden(['author_id'])]
#[UseFactory(PlaceFactory::class)]
final class Place extends Model
{
    /** @use HasFactory<PlaceFactory> */
    use HasFactory, HasUuids;

    protected $attributes = ['address' => null];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['type' => PlaceType::class, 'latitude' => 'float', 'longitude' => 'float'];
    }
}
