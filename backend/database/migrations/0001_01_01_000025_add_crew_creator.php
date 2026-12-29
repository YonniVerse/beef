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
        Schema::table('crews', function (Blueprint $table): void {
            $table->foreignUuid('creator_id')->nullable()->after('city_id')->constrained('users')->nullOnDelete();
        });

        DB::statement(<<<'SQL'
            update crews
            set creator_id = oldest.user_id
            from (
                select distinct on (crew_id) crew_id, user_id
                from crew_members
                order by crew_id, created_at, id
            ) as oldest
            where crews.id = oldest.crew_id
        SQL);
    }

    public function down(): void
    {
        Schema::table('crews', fn (Blueprint $table) => $table->dropConstrainedForeignId('creator_id'));
    }
};
