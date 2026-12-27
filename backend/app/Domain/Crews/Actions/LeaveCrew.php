<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Exceptions\NoCrew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Notifications\Actions\ForgetRecipient;
use App\Domain\Outings\Actions\ForgetOpenAnswers;
use Illuminate\Support\Facades\DB;

final class LeaveCrew
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly ForgetOpenAnswers $forgetOpenAnswers,
        private readonly ForgetRecipient $forgetRecipient,
    ) {}

    public function handle(User $user): void
    {
        try {
            DB::transaction(fn () => $this->leave($user));
        } catch (NoCrew) {
            // Déjà partie : un départ rejoué donne le même résultat.
            return;
        }
    }

    private function leave(User $user): void
    {
        $this->forgetOpenAnswers->handle($this->lockCurrentCrew->handle($user)->id, $user->id);
        $this->forgetRecipient->handle($user->id);
        // La bande reste, même vide : son histoire ne doit pas disparaître avec un départ.
        CrewMember::where('user_id', $user->id)->delete();
    }
}
