<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Model;

/**
 * Téléphone à prévenir, lié à une session : il disparaît avec elle.
 *
 * @property string $id
 * @property string $user_id
 * @property int $session_id
 * @property string $installation_id identifiant donné par Firebase
 */
#[Fillable(['user_id', 'session_id', 'installation_id'])]
final class Device extends Model
{
    use HasUuids;
}
