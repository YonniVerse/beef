<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Outings\Enums\Answer;
use App\Domain\Outings\Models\Outing;
use App\Domain\Outings\Models\OutingAnswer;
use Illuminate\Support\Facades\DB;

final class AnswerOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindOpenOuting $findOpenOuting,
    ) {}

    public function handle(User $user, string $outingId, Answer $answer): Outing
    {
        return DB::transaction(function () use ($user, $outingId, $answer): Outing {
            $outing = $this->findOpenOuting->handle($this->lockCurrentCrew->handle($user)->id, $outingId);

            OutingAnswer::upsert(
                [['outing_id' => $outing->id, 'user_id' => $user->id, 'answer' => $answer->value]],
                ['outing_id', 'user_id'],
                ['answer'],
            );

            return $outing;
        });
    }
}
