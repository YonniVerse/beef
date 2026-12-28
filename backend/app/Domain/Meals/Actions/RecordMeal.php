<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\LockCurrentCrew;
use App\Domain\Crews\Exceptions\CrewNotReady;
use App\Domain\Crews\Models\Crew;
use App\Domain\Goals\Actions\AnnounceGoals;
use App\Domain\Meals\Data\NewMeal;
use App\Domain\Meals\Exceptions\InvalidParticipants;
use App\Domain\Meals\Exceptions\InvalidProof;
use App\Domain\Meals\Models\Meal;
use App\Domain\Notifications\Actions\NotifyMembers;
use App\Domain\Notifications\Data\CrewEvent;
use App\Domain\Notifications\Enums\NotificationType;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

final class RecordMeal
{
    public function __construct(
        private readonly LockCurrentCrew $lockCurrentCrew,
        private readonly FindCrewMeal $findCrewMeal,
        private readonly FindTwinMeal $findTwinMeal,
        private readonly AddShares $addShares,
        private readonly AnnounceGoals $announceGoals,
        private readonly NotifyMembers $notifyMembers,
    ) {}

    public function handle(User $author, NewMeal $input): Meal
    {
        return DB::transaction(function () use ($author, $input): Meal {
            // Le verrou empêche un départ pendant l'enregistrement, et deux ouvertures simultanées de créer deux repas.
            $crew = $this->lockCurrentCrew->handle($author);
            // Un rejeu rend le repas tel quel, sans le ressusciter s'il est supprimé.
            if ($this->isKnown($input->id)) {
                return $this->findCrewMeal->handle($crew->id, $input->id);
            }

            /** @var list<string> $memberIds */
            $memberIds = $crew->members()->pluck('user_id')->all();
            $this->checkParticipants($memberIds, $author, $input->participantIds());
            $this->checkCircumstances($input);
            Place::lockEatery($input->placeId);

            return $this->announceGoals->handle($author, $crew->id, fn (): Meal => $this->open($crew, $author, $input, $memberIds));
        });
    }

    private function isKnown(string $mealId): bool
    {
        return Meal::whereKey($mealId)->exists()
            || DB::table('meal_aliases')->where('id', $mealId)->exists()
            || DB::table('meal_deletions')->where('meal_id', $mealId)->exists();
    }

    /** @param list<string> $memberIds */
    private function open(Crew $crew, User $author, NewMeal $input, array $memberIds): Meal
    {
        $twin = $this->findTwinMeal->handle($crew->id, $input);
        $meal = $twin ?? $this->create($crew, $author, $input, $memberIds);
        if ($twin !== null) {
            $this->completeTwin($twin, $input);
        }

        /** @var list<string> $newcomerIds */
        $newcomerIds = $meal->participants()->syncWithoutDetaching($input->participantIds())['attached'];
        $this->addShares->handle($meal->unsetRelations(), $author, $input->shares);
        $meal->refreshWholeCrew();
        $this->notifyMembers->handle(new CrewEvent(NotificationType::MealToRate, $crew->id, $meal->id, $author->id), $newcomerIds);

        return $meal->unsetRelations();
    }

    /** @param list<string> $memberIds */
    private function create(Crew $crew, User $author, NewMeal $input, array $memberIds): Meal
    {
        return Meal::create([
            'id' => $input->id,
            'crew_id' => $crew->id,
            'place_id' => $input->placeId,
            'author_id' => $author->id,
            'eaten_at' => $input->eatenAt->utc(),
            'mode' => $input->mode,
            'proof_type' => $input->proofType,
            'is_whole_crew' => false,
            'was_revealed' => false,
            'member_ids' => $memberIds,
            ...$input->extras,
        ]);
    }

    private function completeTwin(Meal $twin, NewMeal $input): void
    {
        DB::table('meal_aliases')->insert(['id' => $input->id, 'meal_id' => $twin->id]);
        $missing = array_filter(
            $input->extras,
            fn (int|string|null $value, string $column): bool => $value !== null && $twin->getAttribute($column) === null,
            ARRAY_FILTER_USE_BOTH,
        );
        // Une personne ajoutée maintenant ne doit pas sceller de nouveau des notes déjà lues.
        $twin->update([...$missing, 'was_revealed' => $twin->isRevealed()]);
    }

    /**
     * @param  list<string>  $memberIds
     * @param  list<string>  $participantIds
     */
    private function checkParticipants(array $memberIds, User $author, array $participantIds): void
    {
        if (count($memberIds) < Crew::MINIMUM_MEMBERS) {
            throw new CrewNotReady;
        }
        $isValid = count($participantIds) >= Meal::MINIMUM_PARTICIPANTS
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
        $input->mode->checkExtras($input->extras);
        Meal::checkTime($input->eatenAt);
    }
}
