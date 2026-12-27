<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Goals\Models\Goal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Outings\Models\Outing;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    $this->travelTo('2026-06-15 12:00:00');
    [$this->user, $this->mate, $this->third] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    Sanctum::actingAs($this->user);
});

/** Avancée relue par la synchronisation, comme le fait le téléphone. */
function goalNow(Goal $goal): array
{
    return collect(test()->getJson('/api/v1/sync')->assertOk()->json('goals'))->firstWhere('id', $goal->id);
}

function recordMealWith(User ...$participants): void
{
    $item = MenuItem::first() ?? MenuItem::factory()->create();
    $ids = array_map(fn (User $user): string => $user->id, $participants);

    test()->postJson('/api/v1/meals', [
        'id' => (string) Str::uuid7(), 'placeId' => $item->place_id, 'eatenAt' => now()->toIso8601String(),
        'mode' => 'on_site', 'proofType' => 'position', 'participantIds' => $ids,
        'dishes' => [['menuItemId' => $item->id, 'eaterIds' => $ids]],
    ])->assertCreated();
}

it('counts meals of the current month and year in Antananarivo time', function (): void {
    $month = Goal::factory()->create(['crew_id' => $this->crew->id, 'target' => 2]);
    $year = Goal::factory()->create(['crew_id' => $this->crew->id, 'target' => 9, 'period' => 'year']);
    // Le mois commence le 31 mai à 21 h UTC et l'année le 31 décembre à 21 h UTC.
    foreach (['2025-12-31 20:59:59', '2025-12-31 21:00:00', '2026-05-31 20:59:59', '2026-05-31 21:00:00', '2026-06-15 11:00:00'] as $date) {
        mealOf($this->crew, [$this->user, $this->mate], ['eaten_at' => $date]);
    }

    expect(goalNow($month))->toMatchArray([
        'count' => 2, 'total' => 2, 'isAchieved' => true, 'periodEndsAt' => '2026-06-30T21:00:00+00:00',
    ])->and(goalNow($year))->toMatchArray([
        'count' => 4, 'total' => 9, 'isAchieved' => false, 'periodEndsAt' => '2026-12-31T21:00:00+00:00',
    ]);

    $this->travelTo('2026-06-30 21:00:00');
    expect(goalNow($month))->toMatchArray(['count' => 0, 'isAchieved' => false]);
});

it('counts a takeaway or delivered meal as an outing', function (string $mode): void {
    $goal = Goal::factory()->create(['crew_id' => $this->crew->id]);
    mealOf($this->crew, [$this->user, $this->mate], ['mode' => $mode, 'proof_type' => 'photo', 'eaten_at' => now()]);

    expect(goalNow($goal))->toMatchArray(['count' => 1]);
})->with(['takeaway', 'delivery']);

it('ignores planned outings and meals of another crew', function (): void {
    $goal = Goal::factory()->create(['crew_id' => $this->crew->id]);
    Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id, 'planned_at' => now()]);
    mealOf(crewOf($this->third), [$this->third]);

    expect(goalNow($goal)['count'])->toBe(0);
});

it('judges a whole crew by its members when the meal was recorded', function (): void {
    $goal = Goal::factory()->create(['crew_id' => $this->crew->id, 'is_whole_crew_required' => true]);
    recordMealWith($this->user, $this->mate);
    expect(goalNow($goal)['count'])->toBe(1);

    // Une arrivée n'enlève rien au passé, mais compte pour la suite.
    CrewMember::factory()->for($this->crew)->for($this->third)->create();
    expect(goalNow($goal)['count'])->toBe(1);
    recordMealWith($this->user, $this->mate);
    expect(goalNow($goal)['count'])->toBe(1);
    recordMealWith($this->user, $this->mate, $this->third);
    expect(goalNow($goal)['count'])->toBe(2);

    // Un départ ne rend pas complet un repas où cette personne manquait.
    CrewMember::where('user_id', $this->third->id)->delete();
    expect(goalNow($goal)['count'])->toBe(2);
    recordMealWith($this->user, $this->mate);
    expect(goalNow($goal)['count'])->toBe(3);
});

it('follows the card of a place', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    $goal = Goal::factory()->placeCard($meal->place_id)->create(['crew_id' => $this->crew->id]);
    expect(goalNow($goal))->toMatchArray(['count' => 0, 'total' => 0, 'isAchieved' => false, 'periodEndsAt' => null]);

    eat($meal, [$this->user]);
    expect(goalNow($goal))->toMatchArray(['count' => 1, 'total' => 1, 'isAchieved' => true]);

    MenuItem::factory()->create(['place_id' => $meal->place_id]);
    expect(goalNow($goal))->toMatchArray(['count' => 1, 'total' => 2, 'isAchieved' => false]);
});
