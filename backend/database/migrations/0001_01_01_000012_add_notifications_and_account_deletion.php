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
        $this->createNotifications();
        $this->createDevices();
        $this->allowAccountDeletion();
    }

    // Un compte supprimé n'a plus d'adresse : ces colonnes restent facultatives après un retour en arrière.
    public function down(): void
    {
        DB::unprepared('drop trigger users_touch_meals on users; drop function touch_user_meals;
            alter table users drop constraint users_identity_check;');
        Schema::table('users', fn (Blueprint $table) => $table->dropColumn('deleted_at'));

        foreach (['devices', 'notification_mutes', 'notifications'] as $table) {
            Schema::dropIfExists($table);
        }
    }

    private function createNotifications(): void
    {
        Schema::create('notifications', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('user_id')->constrained()->cascadeOnDelete();
            $table->foreignUuid('crew_id')->constrained();
            $table->foreignUuid('actor_id')->nullable()->constrained('users');
            $table->string('type', 20);
            $table->uuid('subject_id');
            $table->timestampTz('occurred_at')->index();
            $table->timestampTz('read_at')->nullable();
        });

        Schema::create('notification_mutes', function (Blueprint $table): void {
            $table->foreignUuid('user_id')->constrained()->cascadeOnDelete();
            $table->string('topic', 20);
            $table->primary(['user_id', 'topic']);
        });

        DB::unprepared(<<<'SQL'
            alter table notifications add constraint notifications_type_check check (type in ('meal_to_rate',
                'ratings_revealed', 'outing_proposed', 'outing_changed', 'outing_cancelled', 'goal_achieved',
                'member_joined', 'photos_added'));
            alter table notification_mutes add constraint notification_mutes_topic_check check (topic in ('meals_to_rate',
                'ratings_revealed', 'outings', 'outing_reminder', 'goals', 'members', 'photos'));
            create unique index notifications_unread_photos on notifications (user_id, subject_id)
                where type = 'photos_added' and read_at is null;
            alter table notifications add column sync_xid xid8 not null default pg_current_xact_id();
            create index notifications_sync_index on notifications (user_id, sync_xid);
            create trigger notifications_stamp before update on notifications for each row execute function stamp_sync_xid();
            SQL);
    }

    private function createDevices(): void
    {
        Schema::create('devices', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('user_id')->index()->constrained()->cascadeOnDelete();
            // Fermer la session oublie aussi le téléphone.
            $table->foreignId('session_id')->unique()->constrained('personal_access_tokens')->cascadeOnDelete();
            $table->string('installation_id')->unique();
            $table->timestamps();
        });
    }

    private function allowAccountDeletion(): void
    {
        Schema::table('users', function (Blueprint $table): void {
            $table->string('google_id')->nullable()->change();
            $table->string('email')->nullable()->change();
            $table->timestampTz('deleted_at')->nullable();
        });

        // Les repas portent le nom et l'avatar des participants : un changement doit atteindre tous les téléphones.
        DB::unprepared(<<<'SQL'
            alter table users add constraint users_identity_check check (
                deleted_at is not null or (google_id is not null and email is not null));

            create or replace function touch_user_meals() returns trigger language plpgsql as $$
            begin
                update meals set sync_xid = pg_current_xact_id()
                where id in (select meal_id from meal_participants where user_id = new.id);
                return null;
            end $$;

            create trigger users_touch_meals after update on users for each row
                when (old.name is distinct from new.name or old.avatar_url is distinct from new.avatar_url)
                execute function touch_user_meals();
            SQL);
    }
};
