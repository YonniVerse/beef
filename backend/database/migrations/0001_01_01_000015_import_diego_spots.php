<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\File;
use Ramsey\Uuid\Uuid;

return new class extends Migration
{
    public function up(): void
    {
        $cityId = DB::table('cities')->where('slug', 'diego-suarez')->value('id');
        /** @var list<array{osmId: string, name: string, aliases: list<string>, latitude: float, longitude: float}> $spots */
        $spots = File::json(database_path('data/diego-spots.json'));

        DB::table('places')->insertOrIgnore(array_map(fn (array $spot): array => [
            // Dérivé de l'identifiant OpenStreetMap : le même d'une base à l'autre.
            'id' => Uuid::uuid5(Uuid::NAMESPACE_URL, 'https://www.openstreetmap.org/'.$spot['osmId'])->toString(),
            'city_id' => $cityId,
            'osm_id' => $spot['osmId'],
            'name' => $spot['name'],
            'aliases' => json_encode($spot['aliases'], JSON_THROW_ON_ERROR),
            'type' => 'spot',
            'latitude' => $spot['latitude'],
            'longitude' => $spot['longitude'],
            'created_at' => now(),
            'updated_at' => now(),
        ], $spots));
    }

    public function down(): void
    {
        // Rien à défaire : la migration précédente efface les endroits, et l'import se rejoue sans doublon.
    }
};
