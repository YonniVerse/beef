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
        Schema::table('districts', fn (Blueprint $table) => $table->string('osm_id')->unique());
        DB::statement("alter table districts drop constraint districts_outline_check,
            add constraint districts_outline_check check (outline->>'type' in ('Polygon', 'MultiPolygon'))");
    }

    public function down(): void
    {
        DB::statement("alter table districts drop constraint districts_outline_check,
            add constraint districts_outline_check check (outline->>'type' = 'Polygon')");
        Schema::table('districts', fn (Blueprint $table) => $table->dropColumn('osm_id'));
    }
};
