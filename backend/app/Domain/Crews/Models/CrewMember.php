<?php

declare(strict_types=1);

namespace App\Domain\Crews\Models;

use App\Domain\Accounts\Models\User;
use Database\Factories\CrewMemberFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

/**
 * @property string $id
 * @property string $crew_id
 * @property string $user_id
 * @property-read Crew $crew
 * @property-read User $user
 */
#[Fillable(['crew_id', 'user_id'])]
#[UseFactory(CrewMemberFactory::class)]
final class CrewMember extends Model
{
    /** @use HasFactory<CrewMemberFactory> */
    use HasFactory, HasUuids;

    /** @return BelongsTo<Crew, $this> */
    public function crew(): BelongsTo
    {
        return $this->belongsTo(Crew::class);
    }

    /** @return BelongsTo<User, $this> */
    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }
}
