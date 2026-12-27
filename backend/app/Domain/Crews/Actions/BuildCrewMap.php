<?php

declare(strict_types=1);

namespace App\Domain\Crews\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Enums\MealMode;
use App\Domain\Places\Models\District;
use Carbon\CarbonImmutable;
use Illuminate\Support\Collection;
use Illuminate\Support\Facades\DB;

final class BuildCrewMap
{
    public function __construct(private readonly FindCurrentCrew $findCurrentCrew) {}

    /**
     * @return array{
     *     districts: list<array{id: string, name: string, outline: array<string, mixed>, state: string}>,
     *     passports: list<array{userId: string, stamps: list<array{placeId: string, stampedAt: string}>}>
     * }
     */
    public function handle(User $user): array
    {
        $crew = $this->findCurrentCrew->handle($user);

        return ['districts' => $this->districts($crew), 'passports' => $this->passports($crew)];
    }

    /** @return list<array{id: string, name: string, outline: array<string, mixed>, state: string}> */
    private function districts(Crew $crew): array
    {
        /** @var Collection<string, Collection<int, string>> $modes */
        $modes = DB::table('meals')->join('places', 'places.id', '=', 'meals.place_id')
            ->where('meals.crew_id', $crew->id)->whereNotNull('places.district_id')
            ->select('places.district_id', 'meals.mode')->distinct()->get()
            ->groupBy('district_id')->map->pluck('mode');

        return array_values(District::where('city_id', $crew->city_id)->orderBy('name')->get()
            ->map(fn (District $district): array => [
                'id' => $district->id,
                'name' => $district->name,
                'outline' => $district->outline,
                'state' => $this->state($modes->get($district->id)),
            ])->all());
    }

    /** @param Collection<int, string>|null $modes */
    private function state(?Collection $modes): string
    {
        return match (true) {
            $modes === null => 'empty',
            $modes->contains(MealMode::OnSite->value) => 'on_site',
            default => 'delivered',
        };
    }

    /** @return list<array{userId: string, stamps: list<array{placeId: string, stampedAt: string}>}> */
    private function passports(Crew $crew): array
    {
        $stamps = $this->stampsByMember($crew);
        $passports = [];

        foreach ($crew->members()->get() as $member) {
            $passports[] = ['userId' => $member->user_id, 'stamps' => $stamps[$member->user_id] ?? []];
        }

        return $passports;
    }

    /** @return array<string, list<array{placeId: string, stampedAt: string}>> */
    private function stampsByMember(Crew $crew): array
    {
        /** @var Collection<int, object{user_id: string, place_id: string, stamped_at: string}> $rows */
        $rows = DB::table('meals')->join('meal_participants', 'meal_participants.meal_id', '=', 'meals.id')
            ->where('meals.crew_id', $crew->id)->where('meals.mode', MealMode::OnSite->value)
            ->groupBy('meal_participants.user_id', 'meals.place_id')
            ->selectRaw('meal_participants.user_id, meals.place_id, min(meals.eaten_at) as stamped_at')
            ->orderBy('stamped_at')->orderBy('meals.place_id')->get();
        $stamps = [];

        foreach ($rows as $row) {
            $stampedAt = CarbonImmutable::parse($row->stamped_at)->utc()->toIso8601String();
            $stamps[$row->user_id][] = ['placeId' => $row->place_id, 'stampedAt' => $stampedAt];
        }

        return $stamps;
    }
}
