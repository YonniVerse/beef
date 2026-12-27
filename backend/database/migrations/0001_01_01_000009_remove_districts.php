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
        Schema::table('places', fn (Blueprint $table) => $table->dropColumn('district_id'));
        Schema::drop('districts');
    }

    public function down(): void
    {
        // Les contours reviennent avec la migration 0008, rejouée après un retour complet.
        Schema::create('districts', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('city_id')->constrained();
            $table->string('name');
            $table->jsonb('outline');
            $table->string('osm_id')->unique();
            $table->timestamps();
        });
        DB::statement("alter table districts add constraint districts_outline_check check (outline->>'type' in ('Polygon', 'MultiPolygon'))");
        Schema::table('places', fn (Blueprint $table) => $table->foreignUuid('district_id')->nullable()->index()->constrained());
    }
};
