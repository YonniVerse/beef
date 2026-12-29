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
        Schema::create('account_deletions', function (Blueprint $table): void {
            $table->string('google_id_hash', 64)->primary();
            $table->timestampTz('deleted_at')->index();
            $table->boolean('is_adding_blocked');
        });

        foreach (['places', 'menu_items'] as $table) {
            Schema::table($table, function (Blueprint $table): void {
                $table->string('author_key', 64)->nullable();
                $table->index(['author_key', 'created_at']);
            });
        }

        $this->backfillAuthorKeys();
    }

    public function down(): void
    {
        Schema::table('menu_items', fn (Blueprint $table) => $table->dropIndex(['author_key', 'created_at'])->dropColumn('author_key'));
        Schema::table('places', fn (Blueprint $table) => $table->dropIndex(['author_key', 'created_at'])->dropColumn('author_key'));
        Schema::dropIfExists('account_deletions');
    }

    private function backfillAuthorKeys(): void
    {
        $appKey = (string) config('app.key');

        foreach (DB::table('users')->whereNotNull('google_id')->select(['id', 'google_id'])->cursor() as $user) {
            $key = hash_hmac('sha256', $user->google_id, $appKey);
            foreach (['places', 'menu_items'] as $table) {
                DB::table($table)->where('author_id', $user->id)->update(['author_key' => $key]);
            }
        }
    }
};
