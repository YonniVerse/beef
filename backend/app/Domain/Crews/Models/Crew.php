<?php

declare(strict_types=1);

namespace App\Domain\Crews\Models;

use Database\Factories\CrewFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Database\Eloquent\Relations\HasMany;

/**
 * @property string $id
 * @property string $city_id
 * @property string|null $creator_id
 * @property string $name
 * @property string $invite_code
 * @property-read City $city
 * @property-read Collection<int, CrewMember> $members
 */
#[Fillable(['id', 'city_id', 'creator_id', 'name', 'invite_code'])]
#[UseFactory(CrewFactory::class)]
final class Crew extends Model
{
    /** @use HasFactory<CrewFactory> */
    use HasFactory, HasUuids;

    public const MINIMUM_MEMBERS = 2;

    public function isReady(): bool
    {
        return $this->members->count() >= self::MINIMUM_MEMBERS;
    }

    /** @return BelongsTo<City, $this> */
    public function city(): BelongsTo
    {
        return $this->belongsTo(City::class);
    }

    /** @return HasMany<CrewMember, $this> */
    public function members(): HasMany
    {
        return $this->hasMany(CrewMember::class)->orderBy('created_at')->orderBy('id');
    }
}
