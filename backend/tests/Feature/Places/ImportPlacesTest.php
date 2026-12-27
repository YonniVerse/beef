<?php

declare(strict_types=1);

use App\Domain\Places\Enums\PlaceType;
use App\Domain\Places\Models\Place;
use Illuminate\Database\QueryException;
use Ramsey\Uuid\Uuid;

it('imports the Diego places with identifiers that never change', function (): void {
    expect(Place::whereNot('type', 'spot')->count())->toBe(82)
        ->and(Place::where('osm_id', 'way/296238323')->sole()->id)
        ->toBe(Uuid::uuid5(Uuid::NAMESPACE_URL, 'https://www.openstreetmap.org/way/296238323')->toString());
});

it('can be replayed without a duplicate', function (): void {
    (require database_path('migrations/0001_01_01_000005_import_diego_places.php'))->up();
    (require database_path('migrations/0001_01_01_000015_import_diego_spots.php'))->up();

    expect(Place::count())->toBe(112);
});

it('fixes the names and addresses the crew knows', function (): void {
    $known = fn (string $osmId): array => Place::where('osm_id', $osmId)->sole()->only('name', 'address');

    expect($known('node/6642612485'))->toBe(['name' => 'Su e Giù', 'address' => '85 rue Colbert'])
        ->and($known('node/14078692241'))->toBe(['name' => 'Coco Pizza', 'address' => 'avenue Lally Tollendal'])
        ->and(Place::where('name', 'La Bouffe')->count())->toBe(2);
});

it('imports the spots under the name the crew uses', function (string $osmId, string $name, array $aliases): void {
    expect(Place::where('osm_id', $osmId)->sole()->only('name', 'type', 'aliases'))
        ->toBe(['name' => $name, 'type' => PlaceType::Spot, 'aliases' => $aliases]);
})->with([
    ['node/1661842002', 'Place Joffre', ['Général R. Joffre']],
    ['node/12066259869', 'Alliance française', ['Alliance Française Antsiranana', "Scène de l'Alliance", "Bibliothèque de l'Alliance"]],
    ['way/193462496', 'Telma', []],
    ['way/193462494', 'Place Kabary', []],
    ['way/193462500', 'Jardin Tropical', []],
]);

it('limits the other names in the database too', function (): void {
    expect(fn () => Place::factory()->create(['aliases' => ['a', 'b', 'c', 'd', 'e', 'f']]))
        ->toThrow(QueryException::class, 'places_aliases_check');
});
