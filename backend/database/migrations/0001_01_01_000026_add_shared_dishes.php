<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    // Les lignes d'un même plat pris à plusieurs portent le même identifiant. Nul : chacun a pris le sien.
    public function up(): void
    {
        Schema::table('meal_dish_eaters', fn (Blueprint $table) => $table->uuid('shared_id')->nullable());
    }

    public function down(): void
    {
        Schema::table('meal_dish_eaters', fn (Blueprint $table) => $table->dropColumn('shared_id'));
    }
};
