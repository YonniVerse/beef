<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Models;

use App\Domain\Crews\Models\CrewMember;
use Database\Factories\UserFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Relations\HasOne;
use Illuminate\Foundation\Auth\User as Authenticatable;
use Laravel\Sanctum\HasApiTokens;

/**
 * @property string $id
 * @property string $google_id
 * @property string $name
 * @property string $email
 * @property string|null $avatar_url
 */
#[Fillable(['google_id', 'name', 'email', 'avatar_url'])]
#[UseFactory(UserFactory::class)]
final class User extends Authenticatable
{
    /** @use HasFactory<UserFactory> */
    use HasApiTokens, HasFactory, HasUuids;

    /** @return HasOne<CrewMember, $this> */
    public function membership(): HasOne
    {
        return $this->hasOne(CrewMember::class);
    }
}
