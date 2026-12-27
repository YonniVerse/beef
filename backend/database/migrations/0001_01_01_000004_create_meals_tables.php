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
        $this->createPlaces();
        $this->createMeals();
        $this->createRatings();
    }

    public function down(): void
    {
        foreach (['ratings', 'dishes', 'meal_participants', 'meals', 'places', 'districts'] as $table) {
            Schema::dropIfExists($table);
        }
    }

    private function createPlaces(): void
    {
        Schema::create('districts', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('city_id')->constrained();
            $table->string('name');
            $table->jsonb('outline');
            $table->timestamps();
        });
        DB::statement("alter table districts add constraint districts_outline_check check (outline->>'type' = 'Polygon')");

        Schema::create('places', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('city_id')->constrained();
            $table->foreignUuid('district_id')->nullable()->index()->constrained();
            $table->foreignUuid('author_id')->nullable()->constrained('users')->nullOnDelete();
            $table->string('osm_id')->nullable()->unique();
            $table->string('name', 80);
            $table->string('type', 20);
            $table->double('latitude');
            $table->double('longitude');
            $table->timestamps();
        });
        DB::statement("alter table places add constraint places_check check (name <> ''
            and type in ('restaurant', 'fast_food', 'cafe', 'bar', 'street_food')
            and latitude between -90 and 90 and longitude between -180 and 180)");
    }

    private function createMeals(): void
    {
        Schema::create('meals', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('crew_id')->constrained();
            $table->foreignUuid('place_id')->constrained();
            $table->foreignUuid('author_id')->constrained('users');
            $table->timestampTz('eaten_at');
            $table->string('mode', 10);
            $table->string('proof_type', 20);
            $table->timestamps();
            $table->index(['crew_id', 'eaten_at', 'id']);
        });
        DB::statement("alter table meals add constraint meals_check check (mode in ('on_site', 'delivery')
            and proof_type in ('position', 'photo_position', 'photo') and (mode = 'on_site' or proof_type = 'photo'))");

        Schema::create('meal_participants', function (Blueprint $table): void {
            $table->foreignUuid('meal_id')->constrained()->cascadeOnDelete();
            $table->foreignUuid('user_id')->constrained();
            $table->primary(['meal_id', 'user_id']);
        });

        Schema::create('dishes', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('meal_id')->index()->constrained()->cascadeOnDelete();
            $table->string('name', 80);
            $table->bigInteger('price');
            $table->timestamps();
        });
        DB::statement('alter table dishes add constraint dishes_price_check check (price >= 0)');
    }

    private function createRatings(): void
    {
        Schema::create('ratings', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->uuid('meal_id');
            $table->uuid('user_id');
            foreach (['taste', 'quantity', 'price'] as $criterion) {
                $table->smallInteger($criterion);
            }
            foreach (['ambiance', 'welcome', 'delivery'] as $criterion) {
                $table->smallInteger($criterion)->nullable();
            }
            $table->string('comment', 1000)->nullable();
            $table->timestamps();
            $table->unique(['meal_id', 'user_id']);
            // Seule une personne présente au repas peut avoir une note.
            $table->foreign(['meal_id', 'user_id'])->references(['meal_id', 'user_id'])->on('meal_participants')->cascadeOnDelete();
        });
        DB::statement('alter table ratings add constraint ratings_scores_check check (
            taste between 1 and 5 and quantity between 1 and 5 and price between 1 and 5
            and ambiance between 1 and 5 and welcome between 1 and 5 and delivery between 1 and 5)');
    }
};
