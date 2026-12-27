<?php

declare(strict_types=1);

use App\Domain\Places\Actions\LocateDistrict;
use App\Domain\Places\Models\Place;
use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\File;
use Ramsey\Uuid\Uuid;

return new class extends Migration
{
    public function up(): void
    {
        $this->importDistricts();
        $this->attachPlaces();
    }

    public function down(): void
    {
        $imported = DB::table('districts')->whereIn('osm_id', array_column(array_column($this->features(), 'properties'), 'id'));

        DB::table('places')->whereIn('district_id', $imported->clone()->select('id'))->update(['district_id' => null]);
        $imported->delete();
    }

    private function importDistricts(): void
    {
        $cityId = DB::table('cities')->where('slug', 'diego-suarez')->value('id');

        DB::table('districts')->insertOrIgnore(array_map(fn (array $feature): array => [
            // Dérivé de la relation OpenStreetMap : le même d'une base à l'autre.
            'id' => Uuid::uuid5(Uuid::NAMESPACE_URL, 'https://www.openstreetmap.org/relation/'.$feature['properties']['id'])->toString(),
            'city_id' => $cityId,
            'osm_id' => $feature['properties']['id'],
            'name' => $feature['properties']['name'],
            'outline' => json_encode($feature['geometry'], JSON_THROW_ON_ERROR),
            'created_at' => now(),
            'updated_at' => now(),
        ], $this->features()));
    }

    private function attachPlaces(): void
    {
        $locateDistrict = app(LocateDistrict::class);

        // Par identifiant : une pagination par rang sauterait des lieux à mesure qu'ils sont rattachés.
        Place::whereNull('district_id')->eachById(function (Place $place) use ($locateDistrict): void {
            $district = $locateDistrict->handle($place->city_id, $place->latitude, $place->longitude);
            $place->update(['district_id' => $district?->id]);
        });
    }

    /** @return list<array{properties: array{id: string, name: string}, geometry: array<string, mixed>}> */
    private function features(): array
    {
        return File::json(database_path('data/diego-districts.json'))['features'];
    }
};
