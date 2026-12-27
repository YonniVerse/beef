<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;

/** À appeler dans une transaction : les écritures d'une même bande passent alors l'une après l'autre. */
final class LockCurrentCrew
{
    public function __construct(private readonly FindCurrentCrew $findCurrentCrew) {}

    public function handle(User $user): Crew
    {
        Crew::lockForUpdate()->findOrFail($this->findCurrentCrew->handle($user)->id);

        // Relue après l'attente du verrou : la personne a pu partir entre-temps.
        return $this->findCurrentCrew->handle($user);
    }
}
