<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Notifications\Models\Notification;
use Illuminate\Foundation\Testing\DatabaseMigrations;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Testing\TestResponse;
use League\OpenAPIValidation\PSR7\OperationAddress;
use League\OpenAPIValidation\PSR7\ValidatorBuilder;
use Nyholm\Psr7\Factory\Psr17Factory;
use Symfony\Bridge\PsrHttpMessage\Factory\PsrHttpFactory;
use Tests\TestCase;

pest()->extend(TestCase::class)->use(RefreshDatabase::class)->beforeEach(fn () => emptyMenus())->in('Feature');
// La synchronisation compare des transactions : ces tests doivent vraiment valider les leurs.
pest()->extend(TestCase::class)->use(DatabaseMigrations::class)->beforeEach(fn () => emptyMenus())->in('Sync');

/** Les migrations chargent une vraie carte : chaque test part de cartes vides et crée ses plats. */
function emptyMenus(): void
{
    MenuItem::query()->delete();
}

/** Échoue si la réponse s'écarte de ce que openapi.yaml promet pour cette opération. */
function assertMatchesContract(TestResponse $response, string $method, string $path): void
{
    $factory = new Psr17Factory;
    $psrResponse = (new PsrHttpFactory($factory, $factory, $factory, $factory))->createResponse($response->baseResponse);

    // Lu une seule fois : le contrat relu à chaque appel épuise la mémoire de la suite.
    static $validator = null;
    $validator ??= (new ValidatorBuilder)->fromYamlFile(base_path('openapi.yaml'))->getResponseValidator();
    $validator->validate(new OperationAddress($path, $method), $psrResponse);

    expect(true)->toBeTrue();
}

function crewOf(User ...$users): Crew
{
    $crew = Crew::factory()->create();

    foreach ($users as $user) {
        CrewMember::factory()->for($crew)->for($user)->create();
    }

    return $crew;
}

/** Repas déjà enregistré pour la bande, avec ses participants. */
function mealOf(Crew $crew, array $participants, array $attributes = []): Meal
{
    $meal = Meal::factory()->create(['crew_id' => $crew->id, 'author_id' => $participants[0]->id, ...$attributes]);
    $meal->participants()->attach(array_map(fn (User $user): string => $user->id, $participants));

    return $meal;
}

/** @param list<User> $eaters */
function eat(Meal $meal, array $eaters, ?MenuItem $item = null, ?int $taste = null): MenuItem
{
    $item ??= MenuItem::factory()->create(['place_id' => $meal->place_id]);
    $meal->dishes()->firstOrCreate(['menu_item_id' => $item->id], ['price' => $item->sizes[0]['price']]);
    $meal->eatings()->createMany(array_map(
        fn (User $user): array => ['menu_item_id' => $item->id, 'user_id' => $user->id, 'taste' => $taste],
        $eaters,
    ));

    return $item;
}

/** Note d'un repas sur place, avec la même valeur de goût pour chaque plat donné. */
function onSiteScores(int $value = 4, MenuItem ...$items): array
{
    return [
        ...array_fill_keys(['quantity', 'price', 'ambiance', 'welcome'], $value),
        'tastes' => array_map(fn (MenuItem $item): array => ['menuItemId' => $item->id, 'score' => $value], $items),
    ];
}

/** @return array<string, list<string>> identifiants des destinataires, par type de notification */
function notified(): array
{
    return Notification::orderBy('user_id')->get()->groupBy(fn (Notification $sent): string => $sent->type->value)
        ->map(fn ($sent): array => $sent->pluck('user_id')->all())->all();
}
