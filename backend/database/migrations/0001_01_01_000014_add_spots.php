<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        DB::unprepared(<<<'SQL'
            alter table places add column aliases jsonb not null default '[]'
                constraint places_aliases_check check (jsonb_typeof(aliases) = 'array' and jsonb_array_length(aliases) <= 5);
            alter table places drop constraint places_check;
            alter table places add constraint places_check check (name <> ''
                and type in ('restaurant', 'fast_food', 'cafe', 'bar', 'street_food', 'spot')
                and latitude between -90 and 90 and longitude between -180 and 180);
            alter table meals add column eaten_at_place_id uuid references places,
                add constraint meals_eaten_at_check check (mode <> 'on_site' or eaten_at_place_id is null);
            SQL);
    }

    // L'ancien modèle ne connaît pas les endroits : ils sont effacés, ceux ajoutés par les membres compris.
    public function down(): void
    {
        DB::unprepared(<<<'SQL'
            alter table meals drop column eaten_at_place_id;
            update outings set place_id = null where place_id in (select id from places where type = 'spot');
            delete from goals where place_id in (select id from places where type = 'spot');
            delete from places where type = 'spot';
            alter table places drop constraint places_check;
            alter table places add constraint places_check check (name <> ''
                and type in ('restaurant', 'fast_food', 'cafe', 'bar', 'street_food')
                and latitude between -90 and 90 and longitude between -180 and 180);
            alter table places drop column aliases;
            SQL);
    }
};
