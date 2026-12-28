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
        Schema::table('places', function (Blueprint $table): void {
            $table->string('phone', 40)->nullable();
            $table->text('opening_hours')->nullable();
            $table->boolean('is_closed')->default(false);
            $table->string('photo_public_id', 200)->nullable()->unique();
            $table->bigInteger('photo_version')->nullable();
            $table->string('photo_format', 4)->nullable();
            $table->string('photo_credit', 300)->nullable();
        });
        DB::statement("alter table places add constraint places_photo_format_check check (photo_format in ('jpg', 'webp') or photo_format is null)");
    }

    public function down(): void
    {
        Schema::table('places', function (Blueprint $table): void {
            $table->dropUnique(['photo_public_id']);
            $table->dropColumn(['phone', 'opening_hours', 'is_closed', 'photo_public_id', 'photo_version', 'photo_format', 'photo_credit']);
        });
    }
};
