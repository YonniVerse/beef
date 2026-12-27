<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Meals\Models\Meal;
use Illuminate\Foundation\Testing\DatabaseMigrations;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Testing\TestResponse;
use League\OpenAPIValidation\PSR7\OperationAddress;
use League\OpenAPIValidation\PSR7\ValidatorBuilder;
use Nyholm\Psr7\Factory\Psr17Factory;
use Symfony\Bridge\PsrHttpMessage\Factory\PsrHttpFactory;
use Tests\TestCase;

pest()->extend(TestCase::class)->use(RefreshDatabase::class)->in('Feature');
// La synchronisation compare des transactions : ces tests doivent vraiment valider les leurs.
pest()->extend(TestCase::class)->use(DatabaseMigrations::class)->in('Sync');

/** Échoue si la réponse s'écarte de ce que openapi.yaml promet pour cette opération. */
function assertMatchesContract(TestResponse $response, string $method, string $path): void
{
    $factory = new Psr17Factory;
    $psrResponse = (new PsrHttpFactory($factory, $factory, $factory, $factory))->createResponse($response->baseResponse);

    (new ValidatorBuilder)->fromYamlFile(base_path('openapi.yaml'))->getResponseValidator()
        ->validate(new OperationAddress($path, $method), $psrResponse);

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

/** @return array<string, int> */
function onSiteScores(int $value = 4): array
{
    return array_fill_keys(['taste', 'quantity', 'price', 'ambiance', 'welcome'], $value);
}
