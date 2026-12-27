<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Outings\Models\Outing;
use App\Domain\Outings\Models\OutingAnswer;

final class ForgetOpenAnswers
{
    /** Une personne partie ne viendra plus ; ses réponses aux sorties closes restent dans l'histoire. */
    public function handle(string $crewId, string $userId): void
    {
        OutingAnswer::where('user_id', $userId)
            ->whereIn('outing_id', Outing::where('crew_id', $crewId)->whereNull('meal_id')->select('id'))
            ->delete();
    }
}
