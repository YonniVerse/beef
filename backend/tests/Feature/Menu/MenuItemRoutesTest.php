<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Str;
use Laravel\Sanctum\Sanctum;

beforeEach(function (): void {
    Sanctum::actingAs($this->user = User::factory()->create());
    $this->place = Place::orderBy('id')->firstOrFail();
    $this->url = "/api/v1/places/{$this->place->id}/menu-items";
    $this->pizza = ['id' => (string) Str::uuid7(), 'name' => ' Reine ', 'category' => 'pizza', 'sizes' => [['label' => 'PM', 'price' => 22000], ['label' => 'GM', 'price' => null]], 'ingredients' => 'jambon'];
    $this->drink = ['id' => (string) Str::uuid7(), 'name' => 'THB', 'category' => 'drink'];
});

it('adds several dishes at once, replayable', function (): void {
    $items = ['items' => [$this->pizza, $this->drink]];
    $response = $this->postJson($this->url, $items)->assertCreated()
        ->assertJsonPath('data.0.name', 'Reine')->assertJsonPath('data.1.sizes', [['label' => null, 'price' => null]]);

    $replay = $this->postJson($this->url, $items)->assertOk()->assertJsonCount(2, 'data');

    assertMatchesContract($response, 'post', '/places/{place}/menu-items');
    assertMatchesContract($replay, 'post', '/places/{place}/menu-items');
    expect(MenuItem::count())->toBe(2)->and($response->getContent())->not->toContain($this->user->id);
});

it('refuses a name already on the card, ignoring case and accents, and adds nothing', function (): void {
    $known = MenuItem::factory()->create(['name' => 'Végétarienne']);

    $response = $this->postJson($this->url, ['items' => [$this->drink, [...$this->pizza, 'name' => 'VEGETARIENNE']]])
        ->assertConflict()->assertJsonPath('code', 'menu_item_already_exists')->assertJsonPath('menuItemId', $known->id);

    assertMatchesContract($response, 'post', '/places/{place}/menu-items');
    expect(MenuItem::count())->toBe(1);
});

it('frees the name of a retired dish', function (): void {
    MenuItem::factory()->create(['name' => 'Reine', 'is_retired' => true]);

    $this->postJson($this->url, ['items' => [$this->pizza]])->assertCreated();
});

it('refuses an id used at another place', function (): void {
    $other = MenuItem::factory()->create(['place_id' => Place::orderByDesc('id')->firstOrFail()->id]);

    $response = $this->postJson($this->url, ['items' => [[...$this->pizza, 'id' => $other->id]]])
        ->assertConflict()->assertJsonPath('code', 'menu_item_id_taken');

    assertMatchesContract($response, 'post', '/places/{place}/menu-items');
});

it('refuses an invalid batch', function (Closure $items): void {
    $response = $this->postJson($this->url, ['items' => $items->call($this)])->assertUnprocessable();

    assertMatchesContract($response, 'post', '/places/{place}/menu-items');
    expect(MenuItem::count())->toBe(0);
})->with([
    'no size' => [fn (): array => [[...$this->drink, 'sizes' => []]]],
    'size without price' => [fn (): array => [[...$this->drink, 'sizes' => [['label' => 'PM']]]]],
    'two sizes, one unnamed' => [fn (): array => [[...$this->drink, 'sizes' => [['label' => 'PM', 'price' => 1], ['price' => 2]]]]],
    'same size twice' => [fn (): array => [[...$this->drink, 'sizes' => [['label' => 'GM', 'price' => 1], ['label' => 'gm', 'price' => 2]]]]],
    'unknown tag' => [fn (): array => [[...$this->drink, 'tags' => ['halal']]]],
    'long note' => [fn (): array => [[...$this->drink, 'note' => str_repeat('a', 161)]]],
    'empty' => [fn (): array => []],
    'too many' => [fn (): array => array_fill(0, 101, $this->drink)],
    'bad category' => [fn (): array => [[...$this->drink, 'category' => 'soup']]],
    'negative price' => [fn (): array => [[...$this->drink, 'sizes' => [['label' => null, 'price' => -1]]]]],
]);

it('corrects and retires a dish', function (): void {
    $item = MenuItem::factory()->create();

    $response = $this->patchJson("/api/v1/menu-items/{$item->id}", ['name' => 'Reine', 'sizes' => [['price' => null]], 'isRetired' => true])
        ->assertOk()->assertJsonPath('data.isRetired', true)->assertJsonPath('data.sizes', [['label' => null, 'price' => null]]);

    assertMatchesContract($response, 'patch', '/menu-items/{menuItem}');
});

it('refuses to rename a dish like another one', function (): void {
    MenuItem::factory()->create(['name' => 'Reine']);
    $item = MenuItem::factory()->create(['name' => 'Royale']);

    $response = $this->patchJson("/api/v1/menu-items/{$item->id}", ['name' => 'reine'])
        ->assertConflict()->assertJsonPath('code', 'menu_item_already_exists');

    assertMatchesContract($response, 'patch', '/menu-items/{menuItem}');
});

it('does not find an unknown place or dish', function (): void {
    $this->postJson('/api/v1/places/abc/menu-items', ['items' => [$this->drink]])
        ->assertNotFound()->assertJsonPath('code', 'place_not_found');
    $this->patchJson('/api/v1/menu-items/abc', ['name' => 'x'])
        ->assertNotFound()->assertJsonPath('code', 'menu_item_not_found');
});

it('keeps the section, tags and note, and puts new dishes at the end of the card', function (): void {
    MenuItem::factory()->create(['place_id' => $this->place->id, 'position' => 7]);
    $extras = ['section' => ' Nos  pizzas ', 'tags' => ['no_pork', 'no_pork'], 'note' => 'Seulement le week-end'];

    $this->postJson($this->url, ['items' => [[...$this->pizza, ...$extras], $this->drink]])->assertCreated()
        ->assertJsonPath('data.0.section', 'Nos pizzas')->assertJsonPath('data.0.tags', ['no_pork'])
        ->assertJsonPath('data.0.note', 'Seulement le week-end')->assertJsonPath('data.0.position', 8)
        ->assertJsonPath('data.1.section', null)->assertJsonPath('data.1.position', 9);
});

it('decides alone which dishes count', function (string $category, bool $isCounted): void {
    $this->postJson($this->url, ['items' => [[...$this->drink, 'category' => $category, 'isCounted' => ! $isCounted]]])
        ->assertCreated()->assertJsonPath('data.0.isCounted', $isCounted);
})->with([['pizza', true], ['main', true], ['starter', true], ['dessert', true], ['drink', false], ['other', false]]);

it('keeps an exception until the category changes', function (): void {
    $item = MenuItem::factory()->create(['category' => 'pizza', 'is_counted' => false]);
    $patch = fn (array $changes) => $this->patchJson("/api/v1/menu-items/{$item->id}", $changes)->assertOk();

    $patch(['note' => 'Pour enfant', 'isCounted' => true])->assertJsonPath('data.isCounted', false);
    $patch(['category' => 'main'])->assertJsonPath('data.isCounted', true);
});

it('moves a dish to the end when its section changes', function (): void {
    $item = MenuItem::factory()->create(['section' => 'Entrées', 'position' => 0]);
    MenuItem::factory()->create(['section' => 'Desserts', 'position' => 5]);

    $this->patchJson("/api/v1/menu-items/{$item->id}", ['section' => 'Entrées', 'tags' => []])->assertJsonPath('data.position', 0);
    $this->patchJson("/api/v1/menu-items/{$item->id}", ['section' => 'Desserts'])->assertJsonPath('data.position', 6);
});

it('needs an account', function (): void {
    $item = MenuItem::factory()->create();
    app('auth')->forgetGuards();

    $this->postJson($this->url, ['items' => [$this->drink]])->assertUnauthorized();
    $this->patchJson("/api/v1/menu-items/{$item->id}", ['note' => 'x'])->assertUnauthorized();
});
