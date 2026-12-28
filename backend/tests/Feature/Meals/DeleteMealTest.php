<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Photos\Models\Photo;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    Http::preventStrayRequests();
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    $this->item = eat($this->meal, [$this->user]);
    $this->url = "/api/v1/meals/{$this->meal->id}";
    Sanctum::actingAs($this->user);
});

it('deletes a meal opened by mistake, with its photos and notifications', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(['result' => 'ok'])]);
    $photo = Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);
    Notification::factory()->create(['user_id' => $this->mate->id, 'crew_id' => $this->crew->id, 'subject_id' => $this->meal->id]);
    $this->putJson("$this->url/dishes", ['userId' => $this->mate->id, 'dishes' => dishesSent($this->item)])->assertOk();

    assertMatchesContract($this->deleteJson($this->url)->assertNoContent(), 'delete', '/meals/{meal}');
    $this->deleteJson($this->url)->assertNoContent();

    Http::assertSentCount(1);
    expect(Meal::count() + Photo::count() + Notification::count())->toBe(0)
        ->and(DB::table('photo_deletions')->pluck('photo_id')->all())->toBe([$photo->id]);
    $this->putJson("$this->url/dishes", ['dishes' => dishesSent($this->item)])->assertNotFound()->assertJsonPath('code', 'meal_not_found');
});

it('keeps the meal when its photos cannot be erased', function (): void {
    Http::fake(['api.cloudinary.com/*' => Http::response(status: 500)]);
    Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->user->id]);

    assertMatchesContract($this->deleteJson($this->url)->assertServiceUnavailable(), 'delete', '/meals/{meal}');
    expect(Meal::count() + Photo::count())->toBe(2);
});

it('refuses once someone else filled something', function (Closure $fill): void {
    $fill->call($this);
    Sanctum::actingAs($this->user);
    $response = $this->deleteJson($this->url)->assertConflict()->assertJsonPath('code', 'meal_shared');
    assertMatchesContract($response, 'delete', '/meals/{meal}');
    expect(Meal::count())->toBe(1);
})->with([
    'dishes' => [fn () => eat($this->meal, [$this->mate])],
    'photo' => [fn () => Photo::factory()->create(['meal_id' => $this->meal->id, 'author_id' => $this->mate->id])],
]);

it('belongs to the person who opened it', function (): void {
    Sanctum::actingAs($this->mate);
    $response = $this->deleteJson($this->url)->assertForbidden()->assertJsonPath('code', 'not_meal_author');
    assertMatchesContract($response, 'delete', '/meals/{meal}');

    crewOf($this->stranger);
    Sanctum::actingAs($this->stranger);
    $this->deleteJson($this->url)->assertNotFound()->assertJsonPath('code', 'meal_not_found');
    Sanctum::actingAs($this->user);
    $this->deleteJson($this->url)->assertNoContent();
    Sanctum::actingAs($this->stranger);
    $this->deleteJson($this->url)->assertNotFound();
});

it('lets any participant correct the time, within the same limits', function (): void {
    Sanctum::actingAs($this->mate);
    $response = $this->patchJson($this->url, ['eatenAt' => '2026-06-01T20:00:00+03:00'])->assertOk()
        ->assertJsonPath('data.eatenAt', '2026-06-01T17:00:00+00:00')->assertJsonPath('data.placeId', Place::findOrFail($this->meal->place_id)->id);
    assertMatchesContract($response, 'patch', '/meals/{meal}');

    $future = $this->patchJson($this->url, ['eatenAt' => now()->addMinutes(6)->toIso8601String()])
        ->assertUnprocessable()->assertJsonPath('code', 'meal_in_future');
    assertMatchesContract($future, 'patch', '/meals/{meal}');
    $this->patchJson($this->url, ['eatenAt' => null])->assertJsonValidationErrors('eatenAt');
});
