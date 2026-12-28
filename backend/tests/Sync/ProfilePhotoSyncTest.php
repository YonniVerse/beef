<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    config(['services.cloudinary' => ['cloud_name' => 'demo', 'api_key' => 'key', 'api_secret' => 'secret']]);
    [$this->user, $this->mate] = User::factory()->count(2)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    $this->meal = mealOf($this->crew, [$this->user, $this->mate]);
    Sanctum::actingAs($this->user);
});

function cursorAfterEverything(): string
{
    do {
        $page = test()->getJson('/api/v1/sync'.(isset($cursor) ? '?cursor='.urlencode($cursor) : ''))->assertOk();
        $cursor = $page->json('nextCursor');
    } while ($page->json('hasMore'));

    return $cursor;
}

it('sends the meals again when a photo changes', function (): void {
    $cursor = cursorAfterEverything();
    $this->mate->update(['photo_public_id' => 'beef/profiles/mate/new']);

    $page = $this->getJson('/api/v1/sync?cursor='.urlencode($cursor))->assertJsonPath('meals.*.id', [$this->meal->id]);

    assertMatchesContract($page, 'get', '/sync');
    $shown = collect($page->json('meals.0.participants'))->firstWhere('id', $this->mate->id)['avatarUrl'];
    expect($shown)->toContain('beef/profiles/mate/new')
        ->and(collect($page->json('crew.members'))->firstWhere('id', $this->mate->id)['avatarUrl'])->toBe($shown);
});

it('takes the photo back from the phones of the crew after a departure, then says nothing more', function (): void {
    $this->mate->update(['photo_public_id' => 'beef/profiles/mate/new']);
    $cursor = cursorAfterEverything();
    Sanctum::actingAs($this->mate);
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();
    Sanctum::actingAs($this->user);

    $page = $this->getJson('/api/v1/sync?cursor='.urlencode($cursor))->assertJsonPath('meals.*.id', [$this->meal->id]);
    expect(array_filter($page->json('meals.0.participants.*.avatarUrl')))->toBe([]);

    $this->mate->update(['photo_public_id' => 'beef/profiles/mate/newer']);
    $this->getJson('/api/v1/sync?cursor='.urlencode($page->json('nextCursor')))->assertJsonPath('meals', []);
});

it('does not send meals again when only the Google photo changes', function (): void {
    $cursor = cursorAfterEverything();
    $this->mate->update(['avatar_url' => 'https://example.com/new.png']);

    $this->getJson('/api/v1/sync?cursor='.urlencode($cursor))->assertJsonPath('meals', []);
});
