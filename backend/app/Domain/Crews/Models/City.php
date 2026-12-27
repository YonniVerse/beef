<?php

declare(strict_types=1);

namespace App\Domain\Crews\Models;

use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $slug
 * @property string $name
 */
final class City extends Model
{
    use HasUuids;

    public const DEFAULT_SLUG = 'diego-suarez';
}
