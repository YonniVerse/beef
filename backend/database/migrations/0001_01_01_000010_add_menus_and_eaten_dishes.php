<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('places', fn (Blueprint $table) => $table->string('address', 160)->nullable());
        $this->createMenuItems();
        $this->createEatenDishes();
        $this->moveTasteToDishes();
        $this->fixKnownPlaces();
    }

    // Les anciens plats et goûts par repas ne sont pas reconstitués.
    public function down(): void
    {
        foreach (['meal_dish_eaters', 'meal_dishes', 'menu_items'] as $table) {
            Schema::dropIfExists($table);
        }

        Schema::create('dishes', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('meal_id')->index()->constrained()->cascadeOnDelete();
            $table->string('name', 80);
            $table->bigInteger('price');
            $table->timestamps();
        });
        DB::statement('alter table dishes add constraint dishes_price_check check (price >= 0)');
        Schema::table('ratings', fn (Blueprint $table) => $table->smallInteger('taste')->nullable());
        Schema::table('places', fn (Blueprint $table) => $table->dropColumn('address'));
    }

    private function createMenuItems(): void
    {
        Schema::create('menu_items', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('place_id')->constrained();
            $table->foreignUuid('author_id')->nullable()->constrained('users')->nullOnDelete();
            $table->string('name', 80);
            // Nom sans casse ni accents, pour l'unicité. La translittération peut allonger le texte.
            $table->text('name_key');
            $table->string('category', 10);
            $table->bigInteger('price')->nullable();
            $table->string('ingredients', 500)->nullable();
            $table->boolean('is_retired')->default(false);
            $table->timestamps();
        });

        DB::unprepared(<<<'SQL'
            alter table menu_items add constraint menu_items_check check (name <> '' and price >= 0
                and category in ('pizza', 'main', 'starter', 'dessert', 'drink', 'other'));
            create unique index menu_items_name_unique on menu_items (place_id, name_key) where not is_retired;
            alter table menu_items add column sync_xid xid8 not null default pg_current_xact_id();
            create index menu_items_sync_index on menu_items (sync_xid);
            create trigger menu_items_stamp before update on menu_items for each row execute function stamp_sync_xid();
            SQL);
    }

    private function createEatenDishes(): void
    {
        Schema::drop('dishes');

        Schema::create('meal_dishes', function (Blueprint $table): void {
            $table->foreignUuid('meal_id')->constrained()->cascadeOnDelete();
            $table->foreignUuid('menu_item_id')->index()->constrained();
            $table->bigInteger('price')->nullable();
            $table->primary(['meal_id', 'menu_item_id']);
        });

        Schema::create('meal_dish_eaters', function (Blueprint $table): void {
            $table->uuid('meal_id');
            $table->uuid('menu_item_id');
            $table->uuid('user_id');
            $table->smallInteger('taste')->nullable();
            $table->primary(['meal_id', 'menu_item_id', 'user_id']);
            $table->foreign(['meal_id', 'menu_item_id'])->references(['meal_id', 'menu_item_id'])->on('meal_dishes')->cascadeOnDelete();
            $table->foreign(['meal_id', 'user_id'])->references(['meal_id', 'user_id'])->on('meal_participants')->cascadeOnDelete();
        });

        DB::unprepared(<<<'SQL'
            alter table meal_dishes add constraint meal_dishes_price_check check (price >= 0);
            alter table meal_dish_eaters add constraint meal_dish_eaters_taste_check check (taste between 1 and 5);
            create trigger meal_dish_eaters_touch after insert or update or delete on meal_dish_eaters
                for each row execute function touch_meal();
            SQL);
    }

    private function moveTasteToDishes(): void
    {
        DB::unprepared(<<<'SQL'
            alter table ratings drop constraint ratings_scores_check;
            alter table ratings drop column taste;
            alter table ratings add constraint ratings_scores_check check (quantity between 1 and 5
                and price between 1 and 5 and ambiance between 1 and 5 and welcome between 1 and 5
                and delivery between 1 and 5);
            SQL);
    }

    private function fixKnownPlaces(): void
    {
        DB::table('places')->where('osm_id', 'node/6642612485')
            ->update(['name' => 'Su e Giù', 'address' => '85 rue Colbert', 'updated_at' => now()]);
        DB::table('places')->where('osm_id', 'node/14078692241')
            ->update(['address' => 'avenue Lally Tollendal', 'updated_at' => now()]);
    }
};
