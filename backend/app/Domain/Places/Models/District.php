<?php

declare(strict_types=1);

namespace App\Domain\Places\Models;

use App\Domain\Places\Data\Outline;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Model;

// Gardé pour la seule migration 0008, fusionnée donc non modifiable.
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
final class District extends Model
{
    use HasUuids;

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
