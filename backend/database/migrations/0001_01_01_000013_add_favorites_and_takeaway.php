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
        // Pas de numéro de transaction : la synchronisation renvoie tous les favoris de la bande.
        Schema::create('favorites', function (Blueprint $table): void {
            $table->foreignUuid('user_id')->constrained()->cascadeOnDelete();
            $table->foreignUuid('place_id')->constrained()->cascadeOnDelete();
            $table->primary(['user_id', 'place_id']);
        });

        DB::unprepared(<<<'SQL'
            alter table ratings rename column delivery to service;
            alter table meals add column wait_minutes smallint, add column packaging_fee bigint, add column delivery_fee bigint;
            alter table meals drop constraint meals_check;
            alter table meals add constraint meals_check check (mode in ('on_site', 'takeaway', 'delivery')
                and proof_type in ('position', 'photo_position', 'photo') and (mode <> 'delivery' or proof_type = 'photo')
                and wait_minutes between 0 and 600 and packaging_fee >= 0 and delivery_fee >= 0
                and (mode <> 'on_site' or (wait_minutes is null and packaging_fee is null))
                and (mode = 'delivery' or delivery_fee is null));
            SQL);
    }

    // L'ancien modèle ne connaît pas l'emporté : ces repas deviennent des livraisons, qui ont les mêmes critères.
    public function down(): void
    {
        DB::unprepared(<<<'SQL'
            alter table meals drop constraint meals_check;
            alter table meals drop column wait_minutes, drop column packaging_fee, drop column delivery_fee;
            update meals set mode = 'delivery', proof_type = 'photo' where mode = 'takeaway';
            alter table meals add constraint meals_check check (mode in ('on_site', 'delivery')
                and proof_type in ('position', 'photo_position', 'photo') and (mode = 'on_site' or proof_type = 'photo'));
            alter table ratings rename column service to delivery;
            SQL);
        Schema::dropIfExists('favorites');
    }
};
