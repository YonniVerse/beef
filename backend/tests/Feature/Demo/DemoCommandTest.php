<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Outings\Models\Outing;
use App\Domain\Places\Models\Place;
use App\Domain\Ratings\Actions\RateMeal;
use Illuminate\Support\Facades\Artisan;
use Illuminate\Support\Facades\DB;

beforeEach(function (): void {
    app()->detectEnvironment(fn (): string => 'local');
    foreach (['Su e Giù', 'K-Bar Grill'] as $name) {
        MenuItem::factory()->count(3)->create(['place_id' => Place::where('name', $name)->sole()->id]);
    }
});

function demoUser(): User
{
    return User::where('google_id', 'demo-ana')->sole();
}

function pendingMeal(): Meal
{
    return Meal::whereDoesntHave('ratings', fn ($query) => $query->where('user_id', demoUser()->id))->sole();
}

it('refuses to run outside the local environment', function (string $environment): void {
    app()->detectEnvironment(fn (): string => $environment);

    $this->artisan('beef:demo')->assertFailed();

    expect(User::count())->toBe(0);
})->with(['production', 'testing']);

it('creates a group with something to see on every screen', function (): void {
    $this->artisan('beef:demo')->assertSuccessful();
    $ana = demoUser();

    expect(Crew::sole()->members)->toHaveCount(4)
        ->and(Meal::count())->toBe(2)
        ->and(DB::table('favorites')->where('user_id', $ana->id)->count())->toBe(1)
        ->and(DB::table('taste_answers')->where('user_id', $ana->id)->count())->toBeGreaterThan(0)
        ->and(DB::table('goals')->count())->toBe(2)
        ->and(Outing::sole()->answers->pluck('answer')->map->value->sort()->values()->all())->toBe(['absent', 'maybe', 'present'])
        ->and(Outing::sole()->answers->contains('user_id', $ana->id))->toBeFalse();
});

it('keeps the friends ratings hidden until Ana rates', function (): void {
    $this->artisan('beef:demo')->assertSuccessful();
    $ana = demoUser();
    $meal = pendingMeal();

    expect($meal->isRevealed())->toBeFalse()->and($meal->ratings)->toHaveCount(3)
        ->and($meal->ratingsVisibleTo($ana->id))->toBeEmpty();

    rateAsAna($meal);

    expect($meal->fresh()?->isRevealed())->toBeTrue()->and($meal->fresh()?->ratingsVisibleTo($ana->id))->toHaveCount(4);
});

function rateAsAna(Meal $meal): void
{
    $dishes = array_keys($meal->dishesOf(demoUser()->id));
    app(RateMeal::class)->handle(
        demoUser(), $meal->id, ['quantity' => 4, 'price' => 4, 'ambiance' => 4, 'welcome' => 4], array_fill_keys($dishes, 5),
    );
}

it('reuses the same group and leaves other data alone', function (): void {
    $other = User::factory()->create();

    $this->artisan('beef:demo')->assertSuccessful();
    $this->artisan('beef:demo')->assertSuccessful();

    expect(Crew::count())->toBe(1)->and(Meal::count())->toBe(2)->and(Outing::count())->toBe(1)
        ->and(User::count())->toBe(5)->and($other->fresh()?->name)->toBe($other->name);
});

it('adds a meal to rate and an outing once the previous ones are used', function (): void {
    $this->artisan('beef:demo')->assertSuccessful();
    rateAsAna(pendingMeal());
    $this->travel(3)->days();

    $this->artisan('beef:demo')->assertSuccessful();

    expect(Meal::count())->toBe(3)->and(pendingMeal()->ratings)->toHaveCount(3)
        ->and(Outing::where('planned_at', '>', now())->count())->toBe(1);
});

it('prints a command whose token opens the session of Ana', function (): void {
    Artisan::call('beef:demo');

    expect(preg_match("/--es userId (\S+) --es token '([^']+)'/", Artisan::output(), $found))->toBe(1);
    expect($found[1])->toBe(demoUser()->id);
    $this->withToken($found[2])->getJson('/api/v1/crews/current')->assertOk();
});
