<?php

declare(strict_types=1);

namespace App\Domain\Places\Models;

use App\Domain\Places\Data\Polygon;
use Database\Factories\DistrictFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $city_id
 * @property string $name
 * @property array{type: string, coordinates: list<list<array{0: int|float, 1: int|float}>>} $outline
 */
#[Fillable(['city_id', 'name', 'outline'])]
#[UseFactory(DistrictFactory::class)]
final class District extends Model
{
    /** @use HasFactory<DistrictFactory> */
    use HasFactory, HasUuids;

    public function polygon(): Polygon
    {
        return new Polygon($this->outline['coordinates']);
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['outline' => 'array'];
    }
}
