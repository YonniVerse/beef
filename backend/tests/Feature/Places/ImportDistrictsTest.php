<?php

declare(strict_types=1);

use App\Domain\Places\Models\District;
use App\Domain\Places\Models\Place;
use Illuminate\Database\QueryException;
use Ramsey\Uuid\Uuid;

function replayDistrictImport(): void
{
    (require database_path('migrations/0001_01_01_000008_import_diego_districts.php'))->up();
}

it('imports the Diego districts with identifiers that never change', function (): void {
    expect(District::count())->toBe(23)
        ->and(District::where('osm_id', '7746973')->sole()->only(['id', 'name']))->toBe([
            'id' => Uuid::uuid5(Uuid::NAMESPACE_URL, 'https://www.openstreetmap.org/relation/7746973')->toString(),
            'name' => 'Cap Diego',
        ]);
});

it('attaches each place to the district around it', function (): void {
    $counts = District::all()->mapWithKeys(fn (District $district): array => [
        $district->name => Place::where('district_id', $district->id)->count(),
    ]);
    $outside = Place::whereNull('district_id')->pluck('name')->all();

    expect(Place::whereNotNull('district_id')->count())->toBe(73)
        ->and($counts->only(['Place Kabary', 'Bazarikely', 'Avenir'])->all())
        ->toEqualCanonicalizing(['Place Kabary' => 21, 'Bazarikely' => 15, 'Avenir' => 13])
        ->and($outside)->toEqualCanonicalizing([
            'Roméo', 'Zanatany', 'Charlotte Dinamique', 'Takamaka', 'MADAKITECAMP', 'Meva plage restaurant',
            "Bar Restaurant Le Ch'ti Près", 'Mitsako Tsiro', 'Gargote bar La Kaze Créole - DIEGO SUAREZ',
        ]);
});

it('can be replayed without a duplicate and attaches the places left alone', function (): void {
    $attached = Place::whereNotNull('district_id')->firstOrFail();
    $districtId = $attached->district_id;
    $attached->update(['district_id' => null]);

    replayDistrictImport();

    expect(District::count())->toBe(23)->and($attached->refresh()->district_id)->toBe($districtId);
});

it('refuses an outline that is not a surface', function (): void {
    District::factory()->create(['outline' => ['type' => 'Point', 'coordinates' => [0, 0]]]);
})->throws(QueryException::class, 'districts_outline_check');
