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
use Illuminate\Support\Carbon;
use Laravel\Sanctum\HasApiTokens;

/**
 * @property string $id
 * @property string|null $google_id nul une fois le compte supprimé
 * @property string $name
 * @property string|null $email
 * @property string|null $avatar_url
 * @property Carbon|null $deleted_at
 * @property bool $is_adding_blocked
 */
#[Fillable(['google_id', 'name', 'email', 'avatar_url', 'deleted_at', 'is_adding_blocked'])]
#[UseFactory(UserFactory::class)]
final class User extends Authenticatable
{
    /** @use HasFactory<UserFactory> */
    use HasApiTokens, HasFactory, HasUuids;

    protected $rememberTokenName = null;

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['deleted_at' => 'datetime', 'is_adding_blocked' => 'boolean'];
    }

    /** @return HasOne<CrewMember, $this> */
    public function membership(): HasOne
    {
        return $this->hasOne(CrewMember::class);
    }
}
