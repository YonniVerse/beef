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
        Schema::create('orders', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('crew_id')->constrained();
            $table->foreignUuid('place_id')->constrained();
            $table->foreignUuid('author_id')->constrained('users');
            $table->foreignUuid('meal_id')->nullable()->constrained();
            $table->string('mode', 10);
            $table->timestampTz('started_at');
            $table->boolean('is_stopped')->default(false);
            $table->timestampTz('stopped_at')->nullable();
            $table->timestamps();
        });
        Schema::create('order_aliases', function (Blueprint $table): void {
            $table->uuid('id')->primary();
            $table->foreignUuid('order_id')->constrained('orders')->cascadeOnDelete();
        });
        Schema::create('order_deletions', function (Blueprint $table): void {
            $table->uuid('order_id')->primary();
            $table->foreignUuid('crew_id')->constrained();
        });

        DB::unprepared(<<<'SQL'
            alter table orders add constraint orders_mode_check check (mode in ('takeaway', 'delivery'));
            alter table orders add constraint orders_time_check check (not is_stopped or stopped_at is null or stopped_at >= started_at);
            alter table orders add column sync_xid xid8 not null default pg_current_xact_id();
            create index orders_sync_index on orders (crew_id, sync_xid);
            alter table order_deletions add column sync_xid xid8 not null default pg_current_xact_id();
            create index order_deletions_sync_index on order_deletions (crew_id, sync_xid);
            create trigger orders_stamp before update on orders for each row execute function stamp_sync_xid();
            SQL);

    }

    public function down(): void
    {
        Schema::dropIfExists('order_deletions');
        Schema::dropIfExists('order_aliases');
        Schema::dropIfExists('orders');
    }
};
