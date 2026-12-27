<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Crews\Exceptions\CrewNotReady;
use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Exceptions\InvalidParticipants;
use App\Domain\Meals\Exceptions\InvalidProof;
use App\Domain\Meals\Exceptions\MealInFuture;
use App\Domain\Meals\Models\Meal;
use Illuminate\Database\UniqueConstraintViolationException;
use Illuminate\Support\Facades\DB;

final class RecordMeal
{
    private const MINIMUM_PARTICIPANTS = 2;

    private const CLOCK_TOLERANCE_MINUTES = 5;

    public function __construct(
        private readonly FindCurrentCrew $findCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
        private readonly AttachDishes $attachDishes,
    ) {}

    public function handle(User $author, NewMeal $input): Meal
    {
        $crew = $this->findCurrentCrew->handle($author);

        // Un rejeu rend le repas tel quel, même si la bande a changé depuis.
        if (Meal::whereKey($input->id)->exists()) {
            return $this->findCrewMeal->handle($crew->id, $input->id);
        }

        try {
            return DB::transaction(fn (): Meal => $this->create($crew, $author, $input));
        } catch (UniqueConstraintViolationException $exception) {
            return $this->resolveConflict($crew, $input->id, $exception);
        }
    }

    // Le même envoi est arrivé deux fois en même temps, ou l'identifiant sert à une autre bande.
    private function resolveConflict(Crew $crew, string $mealId, UniqueConstraintViolationException $exception): Meal
    {
        return Meal::whereKey($mealId)->exists()
            ? $this->findCrewMeal->handle($crew->id, $mealId)
            : throw $exception;
    }

    private function create(Crew $crew, User $author, NewMeal $input): Meal
    {
        $this->checkParticipants($crew, $author, $input->participantIds);
        $this->checkCircumstances($input);

        $meal = Meal::create([
            'id' => $input->id,
            'crew_id' => $crew->id,
            'place_id' => $input->placeId,
            'author_id' => $author->id,
            'eaten_at' => $input->eatenAt->utc(),
            'mode' => $input->mode,
            'proof_type' => $input->proofType,
        ]);
        $meal->participants()->attach($input->participantIds);
        $this->attachDishes->handle($meal, $input);

        return $meal;
    }

    /** @param list<string> $participantIds */
    private function checkParticipants(Crew $crew, User $author, array $participantIds): void
    {
        // Le verrou empêche un départ pendant l'enregistrement.
        $memberIds = $crew->members()->lockForUpdate()->pluck('user_id')->all();

        if (count($memberIds) < Crew::MINIMUM_MEMBERS) {
            throw new CrewNotReady;
        }

        $isValid = count($participantIds) >= self::MINIMUM_PARTICIPANTS
            && in_array($author->id, $participantIds, true)
            && array_diff($participantIds, $memberIds) === [];

        if (! $isValid) {
            throw new InvalidParticipants;
        }
    }

    private function checkCircumstances(NewMeal $input): void
    {
        if (! $input->mode->allows($input->proofType)) {
            throw new InvalidProof;
        }

        if ($input->eatenAt->gt(now()->addMinutes(self::CLOCK_TOLERANCE_MINUTES))) {
            throw new MealInFuture;
        }
    }
}
