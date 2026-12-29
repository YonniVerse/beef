<?php

declare(strict_types=1);

namespace App\Domain\Accounts\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\Carbon;

/**
 * @property string $google_id_hash
 * @property Carbon $deleted_at
 * @property bool $is_adding_blocked
 */
#[Fillable(['google_id_hash', 'deleted_at', 'is_adding_blocked'])]
final class AccountDeletion extends Model
{
    public $timestamps = false;

    public $incrementing = false;

    protected $primaryKey = 'google_id_hash';

    protected $keyType = 'string';

    protected $table = 'account_deletions';

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['deleted_at' => 'datetime', 'is_adding_blocked' => 'boolean'];
    }
}
