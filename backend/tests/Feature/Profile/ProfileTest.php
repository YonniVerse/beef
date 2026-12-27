<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Photos\Models\Photo;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    Sanctum::actingAs($this->user);
});

it('counts my meals, dishes and photos in this crew', function (): void {
    $meal = mealOf($this->crew, [$this->user, $this->mate]);
    $again = mealOf($this->crew, [$this->user, $this->mate], ['place_id' => $meal->place_id]);
    $item = eat($meal, [$this->user, $this->mate]);
    eat($again, [$this->user], $item);
    eat($again, [$this->mate]);
    Photo::factory()->create(['meal_id' => $meal->id, 'author_id' => $this->user->id]);
    Photo::factory()->create(['meal_id' => $meal->id, 'author_id' => $this->mate->id]);
    // Une ancienne bande ne compte pas.
    eat(mealOf(crewOf($this->stranger), [$this->user, $this->stranger]), [$this->user]);

    $response = $this->getJson('/api/v1/profile')->assertOk()->assertJsonPath('data.id', $this->user->id)
        ->assertJsonPath('data.mealCount', 2)->assertJsonPath('data.dishCount', 1)->assertJsonPath('data.photoCount', 1)
        ->assertJsonPath('data.mutedTopics', []);

    assertMatchesContract($response, 'get', '/profile');
});

it('shows zeros without a crew', function (): void {
    mealOf($this->crew, [$this->user, $this->mate]);
    CrewMember::where('user_id', $this->user->id)->delete();

    $this->getJson('/api/v1/profile')->assertOk()->assertJsonPath('data.mealCount', 0);
});

it('changes my name', function (): void {
    $response = $this->patchJson('/api/v1/profile', ['name' => '  Soa   R. '])->assertOk()->assertJsonPath('data.name', 'Soa R.');

    assertMatchesContract($response, 'patch', '/profile');
    expect($this->mate->fresh()->name)->toBe($this->mate->name);
});

it('refuses an empty or long name', function (string $name): void {
    assertMatchesContract($this->patchJson('/api/v1/profile', ['name' => $name])->assertUnprocessable(), 'patch', '/profile');
})->with(['', '   ', str_repeat('a', 41)]);

it('mutes and restores a topic, replayable', function (): void {
    foreach ([[false, ['photos']], [false, ['photos']], [true, []], [true, []]] as [$isEnabled, $muted]) {
        $response = $this->putJson('/api/v1/profile/notifications', ['topic' => 'photos', 'isEnabled' => $isEnabled])
            ->assertOk()->assertJsonPath('data.mutedTopics', $muted);
        assertMatchesContract($response, 'put', '/profile/notifications');
    }

    $refused = $this->putJson('/api/v1/profile/notifications', ['topic' => 'x', 'isEnabled' => 'oui'])
        ->assertJsonValidationErrors(['topic', 'isEnabled']);
    assertMatchesContract($refused, 'put', '/profile/notifications');
});
