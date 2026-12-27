<?php

declare(strict_types=1);

namespace App\Domain\Outings\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Outings\Exceptions\NotOutingAuthor;
use App\Domain\Outings\Exceptions\OutingClosed;
use App\Domain\Outings\Models\Outing;

final class FindEditableOuting
{
    public function __construct(private readonly FindCrewOuting $findCrewOuting) {}

    /** Sans son auteur dans la bande, une sortie appartient à tous : sinon personne ne pourrait plus l'annuler. */
    public function handle(Crew $crew, string $outingId, User $user): Outing
    {
        $outing = $this->findCrewOuting->handle($crew->id, $outingId);
        $isAuthorHere = $crew->members()->where('user_id', $outing->author_id)->exists();

        if ($isAuthorHere && $outing->author_id !== $user->id) {
            throw new NotOutingAuthor;
        }

        return $outing->isClosed() ? throw new OutingClosed : $outing;
    }
}
