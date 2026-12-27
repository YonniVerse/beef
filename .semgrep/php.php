<?php

class Unsafe extends Model
{
    // ruleid: no-unguarded-model
    protected $guarded = [];
}

// ruleid: no-mass-assignment-from-request
Place::create($request->all());
// ruleid: no-mass-assignment-from-request
$place->update(request()->all());
// ok: no-mass-assignment-from-request
Place::create($request->validated());

// ruleid: no-raw-sql-with-variable
DB::select("SELECT * FROM places WHERE id = $id");
// ruleid: no-raw-sql-with-variable
$query->whereRaw('score > ' . $minimum);
// ok: no-raw-sql-with-variable
$query->whereRaw('score > ?', [$minimum]);
// ok: no-raw-sql-with-variable
DB::statement('CREATE INDEX idx ON places (district_id)');

// ruleid: no-env-outside-config
$timeout = env('REVEAL_DELAY');
// ok: no-env-outside-config
$timeout = config('beef.reveal_delay');

// ruleid: no-debug-call
dd($place);
// ruleid: no-debug-call
dump($place);

// ruleid: no-sensitive-log
Log::info('Connexion', ['password' => $password]);
// ruleid: no-sensitive-log
logger('Jeton reçu', ['token' => $token]);
// ok: no-sensitive-log
Log::info('Repas créé', ['meal_id' => $id]);
// ruleid: no-sensitive-log
Log::info('Position', ['latitude' => $latitude]);
