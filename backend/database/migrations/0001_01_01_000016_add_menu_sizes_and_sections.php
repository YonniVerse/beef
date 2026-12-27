<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        // Retirer `price` retire aussi la contrainte qui le cite : elle est recréée sans lui.
        DB::unprepared(<<<'SQL'
            alter table menu_items add column sizes jsonb not null default '[{"label": null, "price": null}]',
                add column section varchar(80),
                add column position integer not null default 0,
                add column tags jsonb not null default '[]',
                add column note varchar(160),
                add column is_counted boolean not null default true;
            update menu_items set is_counted = category not in ('drink', 'other'), position = ranked.position,
                sizes = jsonb_build_array(jsonb_build_object('label', null::text, 'price', price))
                from (select id, row_number() over (partition by place_id order by id) - 1 as position from menu_items) as ranked
                where ranked.id = menu_items.id;
            alter table menu_items drop column price;
            alter table menu_items add constraint menu_items_check check (name <> '' and section <> '' and position >= 0
                    and category in ('pizza', 'main', 'starter', 'dessert', 'drink', 'other')),
                add constraint menu_items_sizes_check check (jsonb_typeof(sizes) = 'array' and jsonb_array_length(sizes) between 1 and 10),
                add constraint menu_items_tags_check check (jsonb_typeof(tags) = 'array' and tags <@ '["no_pork", "vegetarian"]');
            alter table meal_dishes add column size_label varchar(40);
            SQL);
    }

    // L'ancien modèle n'a qu'un prix par plat : celui de la première taille.
    public function down(): void
    {
        DB::unprepared(<<<'SQL'
            alter table meal_dishes drop column size_label;
            alter table menu_items add column price bigint;
            update menu_items set price = (sizes -> 0 ->> 'price')::bigint;
            alter table menu_items drop constraint menu_items_check;
            alter table menu_items add constraint menu_items_check check (name <> '' and price >= 0
                and category in ('pizza', 'main', 'starter', 'dessert', 'drink', 'other'));
            alter table menu_items drop column sizes, drop column section, drop column position, drop column tags,
                drop column note, drop column is_counted;
            SQL);
    }
};
