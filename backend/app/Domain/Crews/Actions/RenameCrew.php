<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use Illuminate\Support\Facades\DB;

final class RenameCrew
{
    public function __construct(private readonly LockCurrentCrew $lockCurrentCrew) {}

    public function handle(User $user, string $name): Crew
    {
        return DB::transaction(function () use ($user, $name): Crew {
            $crew = $this->lockCurrentCrew->handle($user);
            if ($crew->name !== $name) {
                $crew->update(['name' => $name]);
            }

            return $crew;
        });
    }
}
