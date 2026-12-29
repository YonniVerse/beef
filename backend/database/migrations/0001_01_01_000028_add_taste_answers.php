<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    // Pas de numéro de transaction : la synchronisation renvoie tous les goûts de la bande, comme les favoris.
    public function up(): void
    {
        Schema::create('taste_answers', function (Blueprint $table): void {
            $table->foreignUuid('user_id')->constrained()->cascadeOnDelete();
            $table->string('family', 20);
            $table->string('answer', 10);
            $table->primary(['user_id', 'family']);
        });

        DB::unprepared(<<<'SQL'
            alter table taste_answers add constraint taste_answers_family_check check (family in ('cheese', 'pork', 'beef',
                'chicken', 'fish', 'seafood', 'spicy', 'mushroom', 'vegetables', 'sweet', 'fried', 'pizza', 'burger',
                'rice', 'noodles'));
            alter table taste_answers add constraint taste_answers_answer_check check (answer in ('love', 'meh', 'never'));
            SQL);
    }

    public function down(): void
    {
        Schema::dropIfExists('taste_answers');
    }
};
