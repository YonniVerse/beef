<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Outings\Models\Outing;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    // Sans cela, une seconde qui passe entre deux envois fausse les écarts de deux heures.
    $this->freezeSecond();
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    [$this->user, $this->mate, $this->third, $this->stranger] = User::factory()->count(4)->create()->all();
    $this->crew = crewOf($this->user, $this->mate, $this->third);
    [$this->pizza, $this->cake] = MenuItem::factory()->count(2)->sequence(['name' => 'Reine'], ['name' => 'Tiramisu'])->create()->all();
    $this->first = openingOf($this->pizza, [$this->user, $this->mate], ['mode' => 'takeaway', 'waitMinutes' => 10]);
    $this->second = openingOf($this->cake, [$this->mate, $this->third], [
        'mode' => 'takeaway', 'waitMinutes' => 30, 'packagingFee' => 500, 'eatenAt' => now()->subMinutes(119)->toIso8601String(),
    ]);
    Sanctum::actingAs($this->user);
    $this->postJson('/api/v1/meals', $this->first)->assertCreated();
    Sanctum::actingAs($this->mate);
});

/** @return list<string> */
function dishIds(array $share): array
{
    return array_column($share['dishes'], 'menuItemId');
}

it('joins two openings of the same meal without losing anything', function (): void {
    $response = $this->postJson('/api/v1/meals', $this->second)->assertOk()->assertJsonPath('data.id', $this->first['id'])
        ->assertJsonCount(3, 'data.participants')->assertJsonPath('data.waitMinutes', 10)->assertJsonPath('data.packagingFee', 500);
    $replayed = $this->postJson('/api/v1/meals', $this->second)->assertOk();

    assertMatchesContract($response, 'post', '/meals');
    expect($replayed->json())->toBe($response->json())->and(Meal::count())->toBe(1)
        ->and(Meal::sole()->is_whole_crew)->toBeTrue()
        ->and(dishIds(shareIn($response, $this->user)))->toBe([$this->pizza->id])
        // Sa version remplace celle saisie pour elle.
        ->and(dishIds(shareIn($response, $this->mate)))->toBe([$this->cake->id])
        ->and(shareIn($response, $this->mate)['filledById'])->toBe($this->mate->id)
        ->and(shareIn($response, $this->third)['filledById'])->toBe($this->mate->id)
        // Déjà prévenue de la première ouverture : seule la personne ajoutée l'est encore.
        ->and(notified()['meal_to_rate'])->toEqualCanonicalizing([$this->mate->id, $this->third->id]);
});

it('keeps my own dishes when a late opening guessed others', function (): void {
    $this->putJson("/api/v1/meals/{$this->first['id']}/dishes", ['dishes' => dishesSent($this->pizza)])->assertOk();
    Sanctum::actingAs($this->third);
    $response = $this->postJson('/api/v1/meals', openingOf($this->cake, [$this->third, $this->mate, $this->user], ['mode' => 'takeaway']))->assertOk();

    expect(dishIds(shareIn($response, $this->mate)))->toBe([$this->pizza->id])
        ->and(dishIds(shareIn($response, $this->user)))->toBe([$this->pizza->id]);
});

it('adds up the dishes I sent from two openings', function (): void {
    Sanctum::actingAs($this->user);
    $response = $this->postJson('/api/v1/meals', openingOf($this->cake, [$this->user, $this->mate], ['mode' => 'takeaway']))->assertOk();

    expect(dishIds(shareIn($response, $this->user)))->toEqualCanonicalizing([$this->pizza->id, $this->cake->id])
        ->and(dishIds(shareIn($response, $this->mate)))->toEqualCanonicalizing([$this->pizza->id, $this->cake->id]);
});

it('accepts the rest of the queue under the joined id', function (): void {
    $this->postJson('/api/v1/meals', $this->second)->assertOk();
    $url = "/api/v1/meals/{$this->second['id']}";

    $this->getJson($url)->assertOk()->assertJsonPath('data.id', $this->first['id']);
    $this->putJson("$url/dishes", ['dishes' => dishesSent($this->pizza)])->assertOk()->assertJsonPath('data.id', $this->first['id']);
    $this->patchJson($url, ['waitMinutes' => 12])->assertOk()->assertJsonPath('data.waitMinutes', 12);
    $this->putJson("$url/rating", ['tastes' => [['menuItemId' => $this->pizza->id, 'score' => 4]], 'quantity' => 3, 'price' => 3, 'service' => 3])->assertOk();
    $this->putJson("$url/participation")->assertOk();

    $publicId = $this->postJson("$url/photos/signature")->assertOk()->json('data.fields.public_id');
    $proof = ['publicId' => $publicId, 'version' => 1, 'format' => 'jpg', 'signature' => sha1("public_id=$publicId&version=1secret")];
    $this->postJson("$url/photos", $proof)->assertCreated();
    expect(Photo::sole()->meal_id)->toBe($this->first['id']);

    $outing = Outing::factory()->create(['crew_id' => $this->crew->id, 'author_id' => $this->user->id]);
    $this->putJson("/api/v1/outings/{$outing->id}/meal", ['mealId' => $this->second['id']])->assertOk()
        ->assertJsonPath('data.mealId', $this->first['id']);
});

it('keeps apart what is another meal', function (array $change): void {
    $this->postJson('/api/v1/meals', [...$this->second, ...$change])->assertCreated();
    expect(Meal::count())->toBe(2);
})->with([
    'two hours later' => [fn (): array => ['eatenAt' => now()->subHours(2)->toIso8601String()]],
    'another mode' => [['mode' => 'on_site', 'waitMinutes' => null, 'packagingFee' => null]],
]);

it('never joins the meals of two crews', function (): void {
    $friend = User::factory()->create();
    crewOf($this->stranger, $friend);
    Sanctum::actingAs($this->stranger);
    $this->postJson('/api/v1/meals', openingOf($this->pizza, [$this->stranger, $friend], ['mode' => 'takeaway']))->assertCreated();

    Sanctum::actingAs($this->mate);
    $this->postJson('/api/v1/meals', $this->second)->assertOk();
    Sanctum::actingAs($this->stranger);
    $this->getJson("/api/v1/meals/{$this->second['id']}")->assertNotFound();
    $this->postJson('/api/v1/meals', openingOf($this->pizza, [$this->stranger, $friend], ['id' => $this->second['id']]))->assertNotFound();
});

it('checks a joined opening like any other', function (): void {
    $this->postJson('/api/v1/meals', [...$this->second, 'proofType' => 'position', 'mode' => 'delivery'])->assertUnprocessable();
    $alone = [...$this->second, 'participants' => [['id' => $this->mate->id]]];
    $this->postJson('/api/v1/meals', $alone)->assertUnprocessable()->assertJsonPath('code', 'invalid_participants');
});

it('keeps revealed ratings locked when a late opening adds someone', function (): void {
    $meal = Meal::sole();
    foreach ([$this->user, $this->mate] as $rater) {
        Sanctum::actingAs($rater);
        $scores = ['tastes' => [['menuItemId' => $this->pizza->id, 'score' => 4]], 'quantity' => 3, 'price' => 3, 'service' => 3];
        $this->putJson("/api/v1/meals/{$meal->id}/rating", $scores)->assertOk();
    }

    Sanctum::actingAs($this->third);
    $late = openingOf($this->cake, [$this->third, $this->user], ['mode' => 'takeaway']);
    $response = $this->postJson('/api/v1/meals', $late)->assertOk()->assertJsonPath('data.isRevealed', true)->assertJsonPath('data.ratings', []);
    expect(dishIds(shareIn($response, $this->user)))->toBe([$this->pizza->id]);

    Sanctum::actingAs($this->user);
    $this->putJson("/api/v1/meals/{$meal->id}/rating", [...$scores, 'quantity' => 1])->assertConflict();

    Sanctum::actingAs($this->third);
    $mine = [...$scores, 'tastes' => [['menuItemId' => $this->cake->id, 'score' => 2]]];
    $this->putJson("/api/v1/meals/{$late['id']}/rating", $mine)->assertOk()->assertJsonCount(3, 'data.ratings');
    expect(Rating::count())->toBe(3);
});

it('refuses an opening replayed after the meal was deleted', function (): void {
    Sanctum::actingAs($this->user);
    $twin = openingOf($this->pizza, [$this->user, $this->mate], ['mode' => 'takeaway']);
    $this->postJson('/api/v1/meals', $twin)->assertOk();
    $this->deleteJson("/api/v1/meals/{$twin['id']}")->assertNoContent();

    foreach ([$this->first, $twin] as $input) {
        $this->postJson('/api/v1/meals', $input)->assertNotFound()->assertJsonPath('code', 'meal_not_found');
        $this->deleteJson("/api/v1/meals/{$input['id']}")->assertNoContent();
    }
    expect(Meal::count())->toBe(0)->and(Str::isUuid($twin['id']))->toBeTrue();
});

it('adds a person after the reveal without the dishes guessed for them', function (): void {
    $this->travel(48)->hours();
    $late = openingOf($this->cake, [$this->mate, $this->third], ['mode' => 'takeaway', 'eatenAt' => $this->first['eatenAt']]);
    $response = $this->postJson('/api/v1/meals', $late)->assertOk()->assertJsonCount(3, 'data.participants');

    expect(dishIds(shareIn($response, $this->mate)))->toBe([$this->cake->id])
        ->and(shareIn($response, $this->third))->toMatchArray(['filledById' => null, 'dishes' => []]);
    Sanctum::actingAs($this->third);
    $this->putJson("/api/v1/meals/{$late['id']}/dishes", ['dishes' => dishesSent($this->cake)])->assertOk();
});
