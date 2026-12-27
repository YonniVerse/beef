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
        $this->addCityArea();
        $this->createPhotos();
        $this->trackChanges();
    }

    public function down(): void
    {
        DB::unprepared('drop function if exists stamp_sync_xid, touch_meal cascade');
        Schema::dropIfExists('photo_deletions');
        Schema::dropIfExists('photos');
        Schema::table('places', fn (Blueprint $table) => $table->dropColumn('sync_xid'));
        Schema::table('meals', fn (Blueprint $table) => $table->dropColumn('sync_xid'));
        Schema::table('cities', fn (Blueprint $table) => $table->dropColumn(['latitude', 'longitude', 'radius_km']));
    }

    private function addCityArea(): void
    {
        // Les valeurs par défaut sont celles de Diego, seule ville en base à ce jour.
        Schema::table('cities', function (Blueprint $table): void {
            $table->double('latitude')->default(-12.2787);
            $table->double('longitude')->default(49.2917);
            $table->double('radius_km')->default(40);
        });
        DB::statement('alter table cities alter latitude drop default, alter longitude drop default, alter radius_km drop default');
    }

    private function createPhotos(): void
    {
        Schema::create('photos', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('meal_id')->index()->constrained()->cascadeOnDelete();
            $table->foreignUuid('author_id')->constrained('users');
            $table->string('public_id', 200)->unique();
            $table->bigInteger('version');
            $table->string('format', 4);
            $table->timestamps();
        });
        DB::statement("alter table photos add constraint photos_format_check check (format in ('jpg', 'webp'))");

        Schema::create('photo_deletions', function (Blueprint $table): void {
            $table->uuid('photo_id')->primary();
            $table->string('public_id', 200)->index();
            $table->foreignUuid('crew_id')->constrained();
        });
    }

    // Chaque ligne garde le numéro de la transaction qui l'a écrite, comparable à l'instantané d'une lecture.
    private function trackChanges(): void
    {
        DB::unprepared(<<<'SQL'
            alter table places add column sync_xid xid8 not null default pg_current_xact_id();
            alter table meals add column sync_xid xid8 not null default pg_current_xact_id();
            alter table photo_deletions add column sync_xid xid8 not null default pg_current_xact_id();
            create index places_sync_index on places (sync_xid);
            create index meals_sync_index on meals (crew_id, sync_xid);
            create index photo_deletions_sync_index on photo_deletions (crew_id, sync_xid);

            create or replace function stamp_sync_xid() returns trigger language plpgsql as $$
            begin
                new.sync_xid := pg_current_xact_id();
                return new;
            end $$;

            create or replace function touch_meal() returns trigger language plpgsql as $$
            begin
                update meals set sync_xid = pg_current_xact_id()
                where id = case when tg_op = 'DELETE' then old.meal_id else new.meal_id end;
                return null;
            end $$;

            create trigger places_stamp before update on places for each row execute function stamp_sync_xid();
            create trigger meals_stamp before update on meals for each row execute function stamp_sync_xid();
            create trigger ratings_touch after insert or update or delete on ratings for each row execute function touch_meal();
            create trigger photos_touch after insert or update or delete on photos for each row execute function touch_meal();
            SQL);
    }
};
