<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\CancelContribution;
use App\Domain\Community\Models\Contribution;
use App\Domain\Places\Models\Place;
use Illuminate\Database\QueryException;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    $this->author = User::factory()->create();
    crewOf($this->author);
    Sanctum::actingAs($this->author);
});

function concurrentPlace(User $author, string $name = 'Nom A'): string
{
    return test()->postJson('/api/v1/places', [
        'id' => (string) Str::uuid7(), 'name' => $name, 'type' => 'restaurant',
        'latitude' => -12.5, 'longitude' => 49.5,
    ])->assertCreated()->json('data.id');
}

it('makes a simultaneous place correction wait for the place lock', function (): void {
    $placeId = concurrentPlace($this->author);
    config(['database.connections.writer' => config('database.connections.pgsql')]);
    $other = DB::connection('writer');
    $other->beginTransaction();
    $other->table('places')->where('id', $placeId)->lockForUpdate()->get();
    DB::statement("set lock_timeout = '100ms'");

    $this->withoutExceptionHandling();
    expect(fn () => $this->patchJson("/api/v1/places/$placeId", ['name' => 'Nom B']))
        ->toThrow(QueryException::class, 'lock timeout');
    $other->rollBack();
    $this->patchJson("/api/v1/places/$placeId", ['name' => 'Nom B'])->assertOk();

    expect(Place::findOrFail($placeId)->name)->toBe('Nom B')
        ->and(Contribution::where('subject_id', $placeId)->where('kind', 'update')->count())->toBe(1);
    $other->disconnect();
});

it('makes a simultaneous cancellation wait for the subject lock', function (): void {
    $placeId = concurrentPlace($this->author);
    $this->patchJson("/api/v1/places/$placeId", ['name' => 'Nom B'])->assertOk();
    $contribution = Contribution::where('subject_id', $placeId)->where('kind', 'update')->sole();
    config(['database.connections.writer' => config('database.connections.pgsql')]);
    $other = DB::connection('writer');
    $other->beginTransaction();
    $other->table('places')->where('id', $placeId)->lockForUpdate()->get();
    DB::statement("set lock_timeout = '100ms'");

    $this->withoutExceptionHandling();
    expect(fn () => app(CancelContribution::class)->handle($contribution->id))
        ->toThrow(QueryException::class, 'lock timeout');
    $other->rollBack();
    app(CancelContribution::class)->handle($contribution->id);

    expect(Place::findOrFail($placeId)->name)->toBe('Nom A');
    $other->disconnect();
});
