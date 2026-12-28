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
        Schema::table('users', fn (Blueprint $table) => $table->boolean('is_adding_blocked')->default(false));

        Schema::table('places', function (Blueprint $table): void {
            $table->boolean('is_from_community')->default(false);
            $table->boolean('is_verified')->default(false);
            $table->boolean('is_hidden')->default(false);
            $table->boolean('is_pending')->default(false);
        });

        Schema::table('menu_items', function (Blueprint $table): void {
            $table->boolean('is_from_community')->default(false);
            $table->timestampTz('price_changed_at')->nullable();
        });

        // Les lignes existantes gardent leur origine : seules celles d'un membre en viennent.
        DB::table('places')->whereNotNull('author_id')->update(['is_from_community' => true]);
        DB::table('menu_items')->whereNotNull('author_id')->update(['is_from_community' => true]);

        $this->createContributions();
    }

    public function down(): void
    {
        Schema::dropIfExists('contributions');
        Schema::table('menu_items', fn (Blueprint $table) => $table->dropColumn(['is_from_community', 'price_changed_at']));
        Schema::table('places', fn (Blueprint $table) => $table->dropColumn(['is_from_community', 'is_verified', 'is_hidden', 'is_pending']));
        Schema::table('users', fn (Blueprint $table) => $table->dropColumn('is_adding_blocked'));
    }

    private function createContributions(): void
    {
        Schema::create('contributions', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->string('subject_type', 20);
            $table->uuid('subject_id')->index();
            $table->foreignUuid('author_id')->nullable()->constrained('users')->nullOnDelete();
            $table->string('kind', 20);
            $table->jsonb('before')->nullable();
            $table->jsonb('after')->nullable();
            $table->timestampTz('created_at')->useCurrent();
            $table->timestampTz('cancelled_at')->nullable();
            $table->index(['created_at', 'id']);
        });

        DB::statement("alter table contributions add constraint contributions_subject_check
            check (subject_type in ('place', 'menu_item'))");
        DB::statement("alter table contributions add constraint contributions_kind_check
            check (kind in ('create', 'update', 'import'))");
    }
};
