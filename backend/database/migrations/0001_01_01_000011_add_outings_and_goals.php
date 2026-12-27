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
        $this->rememberWholeCrews();
        $this->createOutings();
        $this->createGoals();
    }

    public function down(): void
    {
        foreach (['goals', 'outing_answers', 'outings'] as $table) {
            Schema::dropIfExists($table);
        }

        DB::unprepared('drop function if exists touch_outing');
        Schema::table('meals', fn (Blueprint $table) => $table->dropColumn('is_whole_crew'));
    }

    // Les départs passés n'ont pas laissé de trace : les anciens repas sont jugés sur les membres encore là.
    private function rememberWholeCrews(): void
    {
        DB::unprepared(<<<'SQL'
            alter table meals add column is_whole_crew boolean;
            update meals set is_whole_crew = not exists (
                select 1 from crew_members
                where crew_members.crew_id = meals.crew_id and crew_members.created_at <= meals.created_at
                and not exists (select 1 from meal_participants
                    where meal_participants.meal_id = meals.id and meal_participants.user_id = crew_members.user_id));
            alter table meals alter column is_whole_crew set not null;
            SQL);
    }

    private function createOutings(): void
    {
        Schema::create('outings', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('crew_id')->constrained();
            $table->foreignUuid('author_id')->constrained('users');
            $table->foreignUuid('place_id')->nullable()->constrained();
            $table->foreignUuid('meal_id')->nullable()->unique()->constrained();
            $table->timestampTz('planned_at');
            $table->timestampTz('cancelled_at')->nullable();
            $table->timestamps();
        });

        Schema::create('outing_answers', function (Blueprint $table): void {
            $table->foreignUuid('outing_id')->constrained()->cascadeOnDelete();
            $table->foreignUuid('user_id')->constrained();
            $table->string('answer', 10);
            $table->primary(['outing_id', 'user_id']);
        });

        DB::unprepared(<<<'SQL'
            alter table outings add constraint outings_state_check check (cancelled_at is null or meal_id is null);
            alter table outing_answers add constraint outing_answers_check check (answer in ('present', 'absent', 'maybe'));
            alter table outings add column sync_xid xid8 not null default pg_current_xact_id();
            create index outings_sync_index on outings (crew_id, sync_xid);

            create or replace function touch_outing() returns trigger language plpgsql as $$
            begin
                update outings set sync_xid = pg_current_xact_id()
                where id = case when tg_op = 'DELETE' then old.outing_id else new.outing_id end;
                return null;
            end $$;

            create trigger outings_stamp before update on outings for each row execute function stamp_sync_xid();
            create trigger outing_answers_touch after insert or update or delete on outing_answers
                for each row execute function touch_outing();
            SQL);
    }

    // Pas de numéro de transaction : l'avancée change sans écriture, la synchronisation renvoie donc tous les objectifs.
    private function createGoals(): void
    {
        Schema::create('goals', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('crew_id')->index()->constrained();
            $table->string('type', 20);
            $table->smallInteger('target')->nullable();
            $table->string('period', 10)->nullable();
            $table->boolean('is_whole_crew_required')->default(false);
            $table->foreignUuid('place_id')->nullable()->constrained();
            $table->timestampTz('removed_at')->nullable();
            $table->timestamps();
        });

        DB::statement("alter table goals add constraint goals_check check (
            (type = 'outing_count' and target is not null and target between 1 and 366
                and period is not null and period in ('month', 'year') and place_id is null)
            or (type = 'place_card' and place_id is not null and target is null and period is null
                and not is_whole_crew_required))");
    }
};
