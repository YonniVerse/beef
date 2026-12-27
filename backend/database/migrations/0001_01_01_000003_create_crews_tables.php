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
        Schema::create('cities', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->string('slug')->unique();
            $table->string('name');
            $table->timestamps();
        });

        Schema::create('crews', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('city_id')->constrained();
            $table->string('name', 40);
            $table->string('invite_code', 8)->unique();
            $table->timestamps();
        });

        DB::statement("alter table crews add constraint crews_name_check check (name <> '' and name = btrim(name))");

        Schema::create('crew_members', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('crew_id')->index()->constrained()->cascadeOnDelete();
            // Une seule bande par compte.
            $table->foreignUuid('user_id')->unique()->constrained()->cascadeOnDelete();
            $table->timestamps();
        });

        // Donnée de référence nécessaire en production, où aucune commande ne peut être lancée à la main.
        DB::table('cities')->insert([
            'id' => '01940000-0000-7000-8000-000000000001',
            'slug' => 'diego-suarez',
            'name' => 'Diego Suarez',
            'created_at' => now(),
            'updated_at' => now(),
        ]);
    }

    public function down(): void
    {
        Schema::dropIfExists('crew_members');
        Schema::dropIfExists('crews');
        Schema::dropIfExists('cities');
    }
};
