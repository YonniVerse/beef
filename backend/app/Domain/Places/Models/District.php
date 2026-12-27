<?php

declare(strict_types=1);

namespace App\Domain\Places\Models;

use App\Domain\Places\Data\Outline;
use Database\Factories\DistrictFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $city_id
 * @property string $osm_id
 * @property string $name
 * @property Geometry $outline
 *
 * @phpstan-import-type Geometry from Outline
 */
#[Fillable(['city_id', 'osm_id', 'name', 'outline'])]
#[UseFactory(DistrictFactory::class)]
final class District extends Model
{
    /** @use HasFactory<DistrictFactory> */
    use HasFactory, HasUuids;

    public function area(): Outline
    {
        return new Outline($this->outline);
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['outline' => 'array'];
    }
}
