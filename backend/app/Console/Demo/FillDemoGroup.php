<?php

declare(strict_types=1);

namespace App\Console\Demo;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\CreateCrew;
use App\Domain\Crews\Actions\JoinCrew;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Actions\CreateGoal;
use App\Domain\Outings\Actions\AnswerOuting;
use App\Domain\Outings\Actions\CreateOuting;
use App\Domain\Outings\Enums\Answer;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Actions\AddFavorite;
use App\Domain\Places\Models\Place;
use App\Domain\Tastes\Actions\ReplaceTastes;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

/** Goes through the same actions as the app, so the demo follows the real rules. */
final class FillDemoGroup
{
    private const NAMES = ['ana' => 'Ana', 'ben' => 'Ben', 'chloe' => 'Chloé', 'dina' => 'Dina'];

    public function __construct(
        private readonly CreateCrew $createCrew,
        private readonly JoinCrew $joinCrew,
        private readonly RecordDemoMeals $recordDemoMeals,
        private readonly CreateOuting $createOuting,
        private readonly AnswerOuting $answerOuting,
        private readonly CreateGoal $createGoal,
        private readonly AddFavorite $addFavorite,
        private readonly ReplaceTastes $replaceTastes,
    ) {}

    /** Can run again: it keeps the group, and only replaces a rated meal or a past outing. */
    public function handle(): User
    {
        return DB::transaction(function (): User {
            $friends = array_map($this->findOrCreateUser(...), array_keys(self::NAMES), self::NAMES);
            $friends = array_combine(array_keys(self::NAMES), $friends);
            $place = Place::where('name', 'Su e Giù')->firstOrFail();
            $crew = $this->findCrew($friends);

            if ($crew === null) {
                $crew = $this->createCrew->handle($friends['ana'], $this->newId(), 'Groupe de démo');
                $this->join($crew, $friends);
                $this->addPreferences($friends, $place);
            } else {
                $this->join($crew, $friends);
            }

            $this->recordDemoMeals->handle($crew, $friends);
            $this->planOuting($crew, $friends, $place);

            return $friends['ana'];
        });
    }

    private function findOrCreateUser(string $key, string $name): User
    {
        return User::firstOrCreate(['google_id' => "demo-$key"], ['name' => $name, 'email' => "$key@example.test"]);
    }

    /** @param array<string, User> $friends */
    private function findCrew(array $friends): ?Crew
    {
        return CrewMember::whereIn('user_id', array_column($friends, 'id'))->first()?->crew;
    }

    /** @param array<string, User> $friends */
    private function join(Crew $crew, array $friends): void
    {
        foreach ($friends as $friend) {
            $this->joinCrew->handle($friend, $crew->invite_code);
        }
    }

    /** @param array<string, User> $friends */
    private function addPreferences(array $friends, Place $place): void
    {
        $this->addFavorite->handle($friends['ana'], $place->id);
        $this->addFavorite->handle($friends['ben'], $place->id);
        $this->replaceTastes->handle($friends['ana'], [
            ['family' => 'cheese', 'answer' => 'love'], ['family' => 'seafood', 'answer' => 'never'],
        ]);
        $this->replaceTastes->handle($friends['ben'], [['family' => 'spicy', 'answer' => 'love']]);
        $this->createGoal->handle($friends['ana'], $this->newId(), ['type' => 'place_card', 'place_id' => $place->id]);
        $this->createGoal->handle($friends['ana'], $this->newId(), ['type' => 'outing_count', 'target' => 4, 'period' => 'month']);
    }

    /**
     * Ana has not answered, so her own choice is left to try.
     *
     * @param  array<string, User>  $friends
     */
    private function planOuting(Crew $crew, array $friends, Place $place): void
    {
        $hasUpcoming = Outing::where('crew_id', $crew->id)->where('planned_at', '>', now())
            ->whereNull('cancelled_at')->whereNull('meal_id')->exists();
        if ($hasUpcoming) {
            return;
        }

        $plannedAt = now('Indian/Antananarivo')->addDays(2)->setTime(19, 30)->utc();
        $outing = $this->createOuting->handle($friends['ben'], $this->newId(), ['planned_at' => $plannedAt, 'place_id' => $place->id]);
        $this->answerOuting->handle($friends['chloe'], $outing->id, Answer::Maybe);
        $this->answerOuting->handle($friends['dina'], $outing->id, Answer::Absent);
    }

    private function newId(): string
    {
        return (string) Str::uuid7();
    }
}
