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
        // À part de l'avatar de Google, réécrit à chaque connexion.
        Schema::table('users', fn (Blueprint $table) => $table->string('photo_public_id', 200)->nullable());
        DB::statement('alter table users add constraint users_photo_check check (deleted_at is null or photo_public_id is null)');

        // Une preuve d'envoi reste valable après l'effacement : la rejouer ne doit pas ramener un fichier disparu.
        Schema::create('profile_photo_deletions', function (Blueprint $table): void {
            $table->string('public_id', 200)->primary();
            $table->timestampTz('created_at')->useCurrent();
        });

        $this->sendMealsAgain();
    }

    public function down(): void
    {
        DB::unprepared(<<<'SQL'
            drop trigger crew_members_touch_meals on crew_members;
            drop trigger users_touch_photo_meals on users;
            drop function touch_member_meals, touch_photo_meals;
            drop trigger users_touch_meals on users;
            create trigger users_touch_meals after update on users for each row
                when (old.name is distinct from new.name or old.avatar_url is distinct from new.avatar_url)
                execute function touch_user_meals();
            SQL);
        Schema::dropIfExists('profile_photo_deletions');
        Schema::table('users', fn (Blueprint $table) => $table->dropColumn('photo_public_id'));
    }

    // Les repas portent la photo des participants, visible par leur seule bande actuelle : l'ancienne ne reçoit que le départ.
    private function sendMealsAgain(): void
    {
        DB::unprepared(<<<'SQL'
            drop trigger users_touch_meals on users;
            create trigger users_touch_meals after update on users for each row
                when (old.name is distinct from new.name) execute function touch_user_meals();

            create or replace function touch_photo_meals() returns trigger language plpgsql as $$
            begin
                update meals set sync_xid = pg_current_xact_id()
                where crew_id = (select crew_id from crew_members where user_id = new.id)
                    and id in (select meal_id from meal_participants where user_id = new.id);
                return null;
            end $$;

            create trigger users_touch_photo_meals after update on users for each row
                when (old.photo_public_id is distinct from new.photo_public_id) execute function touch_photo_meals();

            create or replace function touch_member_meals() returns trigger language plpgsql as $$
            declare
                member crew_members := coalesce(new, old);
            begin
                update meals set sync_xid = pg_current_xact_id()
                where crew_id = member.crew_id
                    and id in (select meal_id from meal_participants where user_id = member.user_id)
                    and exists (select 1 from users where id = member.user_id and photo_public_id is not null);
                return null;
            end $$;

            create trigger crew_members_touch_meals after insert or delete on crew_members
                for each row execute function touch_member_meals();
            SQL);
    }
};
