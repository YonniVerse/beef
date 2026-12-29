<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

// « Poulet ou zébu » cachait deux plats : chacun se goûte et se note à part. Écrit en base, sans le code de l'application.
return new class extends Migration
{
    /** Ancien nom, puis chaque nouveau plat et ses ingrédients. Sans ingrédients, il garde ceux de l'ancien. */
    private const SPLITS = [
        'Tacos poulet ou zébu' => ['Tacos poulet' => null, 'Tacos zébu' => null],
        'Cheeseburger poulet ou zébu' => ['Cheeseburger poulet' => null, 'Cheeseburger zébu' => null],
        'Panini Giù' => [
            'Panini Giù viande hachée' => 'Viande hachée, crème fraîche, mozzarella, tomate, oignons, salade',
            'Panini Giù poulet' => 'Poulet, crème fraîche, mozzarella, tomate, oignons, salade',
        ],
        'Thé chaud ou tisane' => ['Thé chaud' => null, 'Tisane' => null],
        'Martini Bianco ou Rosso' => ['Martini Bianco' => null, 'Martini Rosso' => null],
        'Whisky J&B ou Johnnie Walker' => ['Whisky J&B' => null, 'Whisky Johnnie Walker' => null],
    ];

    public function up(): void
    {
        foreach (self::SPLITS as $name => $parts) {
            $dishes = DB::table('menu_items')->where('name_key', $this->nameKey($name))->where('is_retired', false)->get();

            foreach ($dishes as $dish) {
                // Retiré et non effacé : les repas qui le citent gardent leur plat et leur note.
                DB::table('menu_items')->where('id', $dish->id)->update(['is_retired' => true, 'updated_at' => now()]);

                foreach ($parts as $part => $ingredients) {
                    $this->add($dish, $part, $ingredients);
                }
            }
        }
    }

    public function down(): void
    {
        // Rien à défaire : des repas peuvent déjà citer les nouveaux plats.
    }

    /** Même prix, même section et même place dans la carte. Un membre a pu ajouter ce plat lui-même : le sien reste. */
    private function add(stdClass $dish, string $name, ?string $ingredients): void
    {
        $columns = array_diff_key((array) $dish, ['sync_xid' => true]);

        DB::table('menu_items')->insertOrIgnore([
            ...$columns,
            'id' => (string) Str::uuid7(),
            'name' => $name,
            'name_key' => $this->nameKey($name),
            'ingredients' => $ingredients ?? $dish->ingredients,
            'is_retired' => false,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
    }

    private function nameKey(string $name): string
    {
        return Str::lower(Str::ascii(Str::squish($name)));
    }
};
