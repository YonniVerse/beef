<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Outings\Enums\Answer;
use App\Domain\Outings\Exceptions\OutingClosed;
use App\Domain\Outings\Models\Outing;
use App\Domain\Outings\Models\OutingAnswer;
use Illuminate\Support\Facades\DB;

final class AnswerOuting
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewOuting $findCrewOuting,
    ) {}

    public function handle(User $user, string $outingId, Answer $answer): Outing
    {
        return DB::transaction(function () use ($user, $outingId, $answer): Outing {
            $outing = $this->findCrewOuting->handle($this->lockCurrentCrew->handle($user)->id, $outingId);

            if ($outing->isClosed()) {
                throw new OutingClosed;
            }

            OutingAnswer::upsert(
                [['outing_id' => $outing->id, 'user_id' => $user->id, 'answer' => $answer->value]],
                ['outing_id', 'user_id'],
                ['answer'],
            );

            return $outing;
        });
    }
}
