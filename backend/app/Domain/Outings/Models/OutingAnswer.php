<?php

declare(strict_types=1);

namespace App\Domain\Outings\Models;

use App\Domain\Outings\Enums\Answer;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $outing_id
 * @property string $user_id
 * @property Answer $answer
 */
#[Fillable(['outing_id', 'user_id', 'answer'])]
final class OutingAnswer extends Model
{
    public $incrementing = false;

    public $timestamps = false;

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['answer' => Answer::class];
    }
}
