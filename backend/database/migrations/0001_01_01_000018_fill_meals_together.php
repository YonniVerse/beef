<?php

declare(strict_types=1);

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;

return new class extends Migration
{
    public function up(): void
    {
        $this->giveEachPersonTheirDishes();
        $this->rememberWhoFilled();
        $this->rememberJoinedAndDeletedMeals();
    }

    // L'ancien modèle n'a qu'une taille et un prix par plat : ceux de la première personne.
    public function down(): void
    {
        DB::unprepared(<<<'SQL'
            drop trigger meal_participants_touch on meal_participants;
            drop table meal_deletions, meal_aliases;
            alter table meals drop column member_ids, drop column was_revealed;
            alter table meal_participants drop column filled_by_id;
            create table meal_dishes (
                meal_id uuid not null references meals on delete cascade,
                menu_item_id uuid not null references menu_items,
                price bigint constraint meal_dishes_price_check check (price >= 0),
                size_label varchar(40),
                primary key (meal_id, menu_item_id));
            create index meal_dishes_menu_item_id_index on meal_dishes (menu_item_id);
            insert into meal_dishes (meal_id, menu_item_id, price, size_label)
                select distinct on (meal_id, menu_item_id) meal_id, menu_item_id, price, size_label
                from meal_dish_eaters order by meal_id, menu_item_id, user_id;
            drop index meal_dish_eaters_menu_item_id_index;
            alter table meal_dish_eaters drop constraint meal_dish_eaters_menu_item_id_foreign, drop column size_label, drop column price,
                add constraint meal_dish_eaters_meal_id_menu_item_id_foreign
                    foreign key (meal_id, menu_item_id) references meal_dishes on delete cascade;
            SQL);
    }

    private function giveEachPersonTheirDishes(): void
    {
        DB::unprepared(<<<'SQL'
            alter table meal_dish_eaters add column size_label varchar(40),
                add column price bigint constraint meal_dish_eaters_price_check check (price >= 0);
            update meal_dish_eaters set size_label = meal_dishes.size_label, price = meal_dishes.price from meal_dishes
                where meal_dishes.meal_id = meal_dish_eaters.meal_id and meal_dishes.menu_item_id = meal_dish_eaters.menu_item_id;
            alter table meal_dish_eaters drop constraint meal_dish_eaters_meal_id_menu_item_id_foreign,
                add constraint meal_dish_eaters_menu_item_id_foreign foreign key (menu_item_id) references menu_items;
            create index meal_dish_eaters_menu_item_id_index on meal_dish_eaters (menu_item_id);
            drop table meal_dishes;
            SQL);
    }

    // Avant, l'auteur saisissait pour tous : sans note, la personne n'a encore rien confirmé.
    private function rememberWhoFilled(): void
    {
        DB::unprepared(<<<'SQL'
            alter table meal_participants add column filled_by_id uuid references users;
            update meal_participants set filled_by_id = case when exists (select 1 from ratings
                    where ratings.meal_id = meal_participants.meal_id and ratings.user_id = meal_participants.user_id)
                    then meal_participants.user_id else meals.author_id end
                from meals where meals.id = meal_participants.meal_id and exists (select 1 from meal_dish_eaters
                    where meal_dish_eaters.meal_id = meal_participants.meal_id and meal_dish_eaters.user_id = meal_participants.user_id);
            create trigger meal_participants_touch after insert or update or delete on meal_participants
                for each row execute function touch_meal();
            SQL);
    }

    private function rememberJoinedAndDeletedMeals(): void
    {
        // Les départs passés n'ont pas laissé de trace : la bande d'un ancien repas est celle des membres encore là.
        DB::unprepared(<<<'SQL'
            alter table meals add column was_revealed boolean not null default false, add column member_ids jsonb not null default '[]';
            update meals set member_ids = (select coalesce(jsonb_agg(user_id), '[]') from (
                select user_id from meal_participants where meal_participants.meal_id = meals.id
                union select user_id from crew_members
                    where crew_members.crew_id = meals.crew_id and crew_members.created_at <= meals.created_at) as present);
            alter table meals alter column member_ids drop default;
            create table meal_aliases (
                id uuid primary key,
                meal_id uuid not null references meals on delete cascade);
            create index meal_aliases_meal_id_index on meal_aliases (meal_id);
            create table meal_deletions (
                meal_id uuid primary key,
                crew_id uuid not null references crews,
                sync_xid xid8 not null default pg_current_xact_id());
            create index meal_deletions_sync_index on meal_deletions (crew_id, sync_xid);
            SQL);
    }
};
