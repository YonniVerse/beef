<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\File;
use Illuminate\Support\Str;
use Ramsey\Uuid\Uuid;

// Écrit directement en base, sans le code de l'application : il évoluera, cette migration non.
return new class extends Migration
{
    private const TAGS = ['sans porc' => 'no_pork', 'végétarien' => 'vegetarian'];

    public function up(): void
    {
        foreach (['su-e-giu', 'k-bar-grill'] as $file) {
            $card = File::json(database_path("data/menus/$file.json"));
            $placeId = $card['place']['osmId'] === null
                ? $this->findNearby($card['place']) ?? $this->createPlace($file, $card['place'])
                : DB::table('places')->where('osm_id', $card['place']['osmId'])->value('id');

            // Un lieu fusionné ou supprimé ne doit pas empêcher le serveur de démarrer.
            if ($placeId !== null) {
                $this->importDishes($placeId, $this->dishes($card['sections']));
            }
        }
    }

    public function down(): void
    {
        // Rien à défaire : des repas peuvent citer ces plats, et l'import se rejoue sans doublon.
    }

    /**
     * Un membre a pu ajouter le lieu lui-même : le sien est gardé s'il porte ce nom à moins de 100 m.
     *
     * @param  array{name: string, latitude: float, longitude: float}  $place
     */
    private function findNearby(array $place): ?string
    {
        $metresPerDegree = 111195;

        return DB::table('places')->orderBy('id')->get(['id', 'name', 'aliases', 'latitude', 'longitude'])
            ->first(function (stdClass $known) use ($place, $metresPerDegree): bool {
                $names = [$known->name, ...json_decode($known->aliases, true, flags: JSON_THROW_ON_ERROR)];
                $north = ($known->latitude - $place['latitude']) * $metresPerDegree;
                $east = ($known->longitude - $place['longitude']) * $metresPerDegree * cos(deg2rad($place['latitude']));

                return hypot($north, $east) < 100
                    && in_array($this->nameKey($place['name']), array_map($this->nameKey(...), $names), true);
            })?->id;
    }

    /** @param array{name: string, address: string, latitude: float, longitude: float} $place */
    private function createPlace(string $file, array $place): string
    {
        // Dérivé du nom du fichier : le même d'une base à l'autre. Il existe déjà si le lieu a été renommé ou déplacé.
        $id = Uuid::uuid5(Uuid::NAMESPACE_URL, "beef:menus/$file")->toString();
        DB::table('places')->insertOrIgnore([
            'id' => $id,
            'city_id' => DB::table('cities')->where('slug', 'diego-suarez')->value('id'),
            'name' => $place['name'],
            'address' => $place['address'],
            'type' => 'restaurant',
            'latitude' => $place['latitude'],
            'longitude' => $place['longitude'],
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        return $id;
    }

    /**
     * @param  list<array<string, mixed>>  $sections
     * @return array<string, array<string, mixed>> colonnes de chaque plat, par nom normalisé
     */
    private function dishes(array $sections): array
    {
        $dishes = [];

        foreach ($sections as $section) {
            foreach ($section['items'] as $item) {
                $tags = array_map(fn (string $label): string => self::TAGS[$label], $item['tags'] ?? []);
                $dishes[$this->nameKey($item['name'])] = [
                    'name' => $item['name'],
                    'category' => $section['category'],
                    'sizes' => json_encode($item['prices'], JSON_THROW_ON_ERROR),
                    'ingredients' => $item['ingredients'] ?? null,
                    'section' => $section['name'],
                    'position' => count($dishes),
                    'tags' => json_encode($tags, JSON_THROW_ON_ERROR),
                    'note' => $item['note'] ?? null,
                    'is_counted' => $item['isCounted'] ?? $section['isCounted'],
                    'is_retired' => false,
                    'updated_at' => now(),
                ];
            }
        }

        return $dishes;
    }

    /** @param array<string, array<string, mixed>> $dishes */
    private function importDishes(string $placeId, array $dishes): void
    {
        // Le plat à la carte passe avant un ancien plat retiré du même nom : `pluck` garde le dernier.
        $knownIds = DB::table('menu_items')->where('place_id', $placeId)
            ->orderByDesc('is_retired')->orderBy('id')->pluck('id', 'name_key');
        DB::table('menu_items')->where('place_id', $placeId)->where('is_retired', false)
            ->whereNotIn('name_key', array_map(strval(...), array_keys($dishes)))
            ->update(['is_retired' => true, 'updated_at' => now()]);

        foreach ($dishes as $key => $dish) {
            if ($knownIds->has($key)) {
                DB::table('menu_items')->where('id', $knownIds[$key])->update($dish);
            } else {
                DB::table('menu_items')->insert([
                    ...$dish, 'id' => (string) Str::uuid7(), 'place_id' => $placeId, 'name_key' => (string) $key, 'created_at' => now(),
                ]);
            }
        }
    }

    private function nameKey(string $name): string
    {
        return Str::lower(Str::ascii(Str::squish($name)));
    }
};
