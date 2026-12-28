<?php

declare(strict_types=1);

namespace App\Domain\Community\Models;

use App\Domain\Accounts\Models\User;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;
use Illuminate\Support\Carbon;

/**
 * @property string $id
 * @property string $subject_type
 * @property string $subject_id
 * @property string|null $author_id
 * @property string $kind
 * @property array<string, mixed>|null $before
 * @property array<string, mixed>|null $after
 * @property Carbon $created_at
 * @property Carbon|null $cancelled_at
 */
#[Fillable(['subject_type', 'subject_id', 'author_id', 'kind', 'before', 'after', 'cancelled_at'])]
final class Contribution extends Model
{
    use HasUuids;

    public const UPDATED_AT = null;

    /** @return BelongsTo<User, $this> */
    public function author(): BelongsTo
    {
        return $this->belongsTo(User::class, 'author_id');
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['before' => 'array', 'after' => 'array', 'created_at' => 'datetime', 'cancelled_at' => 'datetime'];
    }
}
