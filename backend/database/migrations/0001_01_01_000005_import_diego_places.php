<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\File;
use Ramsey\Uuid\Uuid;

// Les quartiers n'existent pas encore : la migration qui ajoutera leurs contours devra rattacher ces lieux.
return new class extends Migration
{
    public function up(): void
    {
        $cityId = DB::table('cities')->where('slug', 'diego-suarez')->value('id');
        /** @var list<array{osmId: string, name: string, type: string, latitude: float, longitude: float}> $places */
        $places = File::json(database_path('data/diego-places.json'));

        DB::table('places')->insertOrIgnore(array_map(fn (array $place): array => [
            // Dérivé de l'identifiant OpenStreetMap : le même d'une base à l'autre.
            'id' => Uuid::uuid5(Uuid::NAMESPACE_URL, 'https://www.openstreetmap.org/'.$place['osmId'])->toString(),
            'city_id' => $cityId,
            'osm_id' => $place['osmId'],
            'name' => $place['name'],
            'type' => $place['type'],
            'latitude' => $place['latitude'],
            'longitude' => $place['longitude'],
            'created_at' => now(),
            'updated_at' => now(),
        ], $places));
    }

    public function down(): void
    {
        // Rien à défaire : des repas peuvent viser ces lieux, et l'import se rejoue sans doublon.
    }
};
