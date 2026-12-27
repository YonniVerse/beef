<?php

declare(strict_types=1);

use App\Domain\Places\Models\Place;
use Ramsey\Uuid\Uuid;

it('imports the Diego places with identifiers that never change', function (): void {
    expect(Place::whereNotNull('osm_id')->count())->toBe(82)
        ->and(Place::where('osm_id', 'way/296238323')->sole()->id)
        ->toBe(Uuid::uuid5(Uuid::NAMESPACE_URL, 'https://www.openstreetmap.org/way/296238323')->toString());
});

it('can be replayed without a duplicate', function (): void {
    (require database_path('migrations/0001_01_01_000005_import_diego_places.php'))->up();

    expect(Place::count())->toBe(82);
});
