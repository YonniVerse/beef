<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Notifications\Models\Notification;
use App\Domain\Tastes\Enums\TasteAnswer;
use App\Domain\Tastes\Enums\TasteFamily;
use Illuminate\Log\Events\MessageLogged;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Event;
use Illuminate\Testing\TestResponse;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    [$this->user, $this->mate, $this->stranger] = User::factory()->count(3)->create()->all();
    $this->crew = crewOf($this->user, $this->mate);
    Sanctum::actingAs($this->user);
});

/** @param array<string, string> $answers réponse par famille */
function sendTastes(array $answers): TestResponse
{
    $list = array_map(fn (string $family, string $answer): array => compact('family', 'answer'), array_keys($answers), $answers);

    return test()->putJson('/api/v1/profile/tastes', ['answers' => $list]);
}

/** @return array<string, array<string, string>> goûts reçus par ce lecteur, par personne puis par famille */
function tastesSeenBy(User $reader): array
{
    Sanctum::actingAs($reader);
    $response = test()->getJson('/api/v1/sync')->assertOk();
    assertMatchesContract($response, 'get', '/sync');

    return array_map(
        fn (array $answers): array => array_column($answers, 'answer', 'family'),
        array_column($response->json('tastes'), 'answers', 'userId'),
    );
}

it('replaces every answer at once, replays included', function (): void {
    foreach ([1, 2] as $attempt) {
        assertMatchesContract(sendTastes(['cheese' => 'love', 'pork' => 'never'])->assertNoContent(), 'put', '/profile/tastes');
    }
    expect(tastesSeenBy($this->user))->toBe([$this->user->id => ['cheese' => 'love', 'pork' => 'never']]);

    sendTastes(['pork' => 'meh'])->assertNoContent();
    expect(tastesSeenBy($this->user))->toBe([$this->user->id => ['pork' => 'meh']]);

    sendTastes([])->assertNoContent();
    expect(tastesSeenBy($this->user))->toBe([])->and(DB::table('taste_answers')->count())->toBe(0);
});

it('accepts every family and every answer', function (): void {
    foreach (TasteAnswer::cases() as $answer) {
        $all = array_fill_keys(array_column(TasteFamily::cases(), 'value'), $answer->value);
        sendTastes($all)->assertNoContent();
        expect(tastesSeenBy($this->user)[$this->user->id])->toEqualCanonicalizing($all);
    }
});

it('shows the tastes to the current crew only', function (): void {
    crewOf($this->stranger);
    $loner = User::factory()->create();
    sendTastes(['fish' => 'love'])->assertNoContent();

    expect(tastesSeenBy($this->mate))->toBe([$this->user->id => ['fish' => 'love']])
        ->and(tastesSeenBy($this->stranger))->toBe([])
        ->and(tastesSeenBy($loner))->toBe([]);
});

it('never touches the tastes of someone else', function (): void {
    sendTastes(['fish' => 'love'])->assertNoContent();
    Sanctum::actingAs($this->mate);
    test()->putJson('/api/v1/profile/tastes', ['userId' => $this->user->id, 'answers' => []])->assertNoContent();

    expect(tastesSeenBy($this->mate))->toBe([$this->user->id => ['fish' => 'love']]);
});

it('keeps the tastes of a person without crew, and hides both sides after a departure', function (): void {
    sendTastes(['rice' => 'love'])->assertNoContent();
    Sanctum::actingAs($this->mate);
    sendTastes(['pizza' => 'meh'])->assertNoContent();
    Sanctum::actingAs($this->user);
    $this->deleteJson('/api/v1/crews/current/membership')->assertNoContent();

    expect(tastesSeenBy($this->mate))->toBe([$this->mate->id => ['pizza' => 'meh']])
        ->and(tastesSeenBy($this->user))->toBe([$this->user->id => ['rice' => 'love']]);

    CrewMember::factory()->for(crewOf($this->stranger))->for($this->user)->create();
    expect(tastesSeenBy($this->stranger))->toBe([$this->user->id => ['rice' => 'love']]);
});

it('sends the tastes again on every pass, even unchanged', function (): void {
    sendTastes(['rice' => 'love'])->assertNoContent();
    $first = $this->getJson('/api/v1/sync')->assertOk();
    $next = $this->getJson('/api/v1/sync?cursor='.urlencode($first->json('nextCursor')))->assertOk();

    expect($next->json('tastes'))->toBe($first->json('tastes'))->toHaveCount(1);
});

it('refuses an invalid list and keeps the previous one', function (mixed $answers): void {
    sendTastes(['rice' => 'love'])->assertNoContent();

    $response = $this->putJson('/api/v1/profile/tastes', $answers === 'missing' ? [] : ['answers' => $answers])->assertUnprocessable();
    assertMatchesContract($response, 'put', '/profile/tastes');
    expect(tastesSeenBy($this->user))->toBe([$this->user->id => ['rice' => 'love']]);
})->with([
    'missing' => ['missing'],
    'null' => [null],
    'text' => ['rice'],
    'object' => [['rice' => 'love']],
    'items not objects' => [['rice']],
    'unknown family' => [[['family' => 'religion', 'answer' => 'never']]],
    'unknown answer' => [[['family' => 'rice', 'answer' => 'hate']]],
    'no answer' => [[['family' => 'rice']]],
    'same family twice' => [[['family' => 'rice', 'answer' => 'love'], ['family' => 'rice', 'answer' => 'never']]],
]);

it('never writes a taste in the logs nor in a notification', function (): void {
    $logged = [];
    Event::listen(MessageLogged::class, function (MessageLogged $event) use (&$logged): void {
        $logged[] = $event->message;
    });
    sendTastes(['pork' => 'never'])->assertNoContent();
    sendTastes(['pork' => 'unknown'])->assertUnprocessable();

    expect($logged)->toBe([])->and(Notification::count())->toBe(0);
});

it('refuses the tastes sent while the account is being deleted', function (): void {
    // La requête a passé l'authentification juste avant la suppression.
    User::whereKey($this->user->id)->update(['deleted_at' => now()]);

    sendTastes(['rice' => 'love'])->assertUnauthorized();
    expect(DB::table('taste_answers')->count())->toBe(0);
});

it('needs a token', function (): void {
    app('auth')->forgetGuards();
    assertMatchesContract(sendTastes(['rice' => 'love'])->assertUnauthorized(), 'put', '/profile/tastes');
});

it('limits the writes', function (): void {
    for ($attempt = 1; $attempt <= 30; $attempt++) {
        sendTastes(['rice' => 'love'])->assertNoContent();
    }
    sendTastes(['rice' => 'love'])->assertTooManyRequests();
});
