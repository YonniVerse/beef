<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Actions\FindCardPlace;
use App\Domain\Menu\Actions\ImportMenu;
use App\Domain\Menu\Actions\PlanMenuImport;
use App\Domain\Menu\Data\MenuCard;
use App\Domain\Menu\Data\MenuChanges;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Enums\PlaceType;
use App\Domain\Places\Exceptions\PlaceIsSpot;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\File;
use Illuminate\Validation\ValidationException;

beforeEach(function (): void {
    $this->place = Place::where('osm_id', 'node/6642612485')->sole();
});

function cardFile(string $name): string
{
    return database_path("data/menus/$name.json");
}

/** @param list<array<string, mixed>> $items */
function cardWith(array $items, array $section = []): MenuCard
{
    return MenuCard::fromArray(['place' => ['name' => 'Chez nous'], 'currency' => 'MGA', 'sections' => [
        ['name' => 'Pizzas', 'category' => 'pizza', 'items' => $items, ...$section],
    ]]);
}

/** @return array<string, mixed> */
function dishNamed(string $name, ?int $price = 1000): array
{
    return ['name' => $name, 'prices' => [['label' => null, 'price' => $price]]];
}

function importCard(MenuCard $card): array
{
    $changes = app(ImportMenu::class)->handle(test()->place->id, $card);

    return [count($changes->added), count($changes->changed), count($changes->retired)];
}

function runMenuMigration(): void
{
    (require database_path('migrations/0001_01_01_000017_import_first_menus.php'))->up();
}

it('loads the Su e Giù card by migration, replayable', function (): void {
    $ownCard = fn () => MenuItem::where('place_id', $this->place->id)->orderBy('position');
    runMenuMigration();
    $ids = $ownCard()->pluck('id');
    runMenuMigration();

    $card = $ownCard()->get();
    $named = fn (string $name): MenuItem => $card->sole('name', $name);

    expect($card)->toHaveCount(130)->and($card->pluck('id')->all())->toBe($ids->all())
        ->and($card->pluck('section')->unique()->take(3)->values()->all())
        ->toBe(['Pizzas, base sauce tomate', 'Pizzas, base crème fraîche', 'Pasta'])
        ->and($named('Marinara')->tags)->toBe(['no_pork', 'vegetarian'])
        ->and($named('Lasagnes')->note)->toBe('Seulement le week-end')
        ->and($named('Bambino')->is_counted)->toBeFalse()
        ->and($named('Romana')->is_counted)->toBeTrue()
        ->and($named('Coca-Cola')->is_counted)->toBeFalse()
        ->and($named('Coca-Cola')->sizes)->toBe([['label' => 'PM', 'price' => 5000], ['label' => 'GM', 'price' => 8000]]);
});

it('creates K-Bar Grill with its card, replayable', function (): void {
    runMenuMigration();
    runMenuMigration();

    $place = Place::where('name', 'K-Bar Grill')->sole();

    expect($place->only('address', 'type', 'latitude', 'longitude'))->toBe([
        'address' => '1 rue Colbert', 'type' => PlaceType::Restaurant, 'latitude' => -12.269302, 'longitude' => 49.293445,
    ])->and(MenuItem::where('place_id', $place->id)->count())->toBe(84);
});

it('uses the K-Bar Grill a member already added', function (): void {
    Place::where('name', 'K-Bar Grill')->delete();
    $theirs = Place::factory()->create(['name' => 'K-BAR GRILL', 'latitude' => -12.2697, 'longitude' => 49.2938]);

    runMenuMigration();

    expect(Place::where('address', '1 rue Colbert')->count())->toBe(0)
        ->and(MenuItem::where('place_id', $theirs->id)->count())->toBe(84);
});

it('writes by migration exactly what the import would write', function (string $file): void {
    $known = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'ROMANA']);
    $gone = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'Reine']);
    $retired = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'marinara', 'is_retired' => true]);
    runMenuMigration();

    $card = MenuCard::fromArray(File::json(cardFile($file)));
    $placeId = app(FindCardPlace::class)->handle($card)->id;

    expect(app(PlanMenuImport::class)->handle($placeId, $card))->toEqual(new MenuChanges([], [], []))
        ->and(MenuItem::where('place_id', $placeId)->where('is_retired', false)->count())->toBe(count($card->dishes))
        ->and($known->refresh()->name)->toBe('Romana')
        ->and($retired->refresh()->only('name', 'is_retired'))->toBe(['name' => 'Marinara', 'is_retired' => false])
        ->and($gone->refresh()->is_retired)->toBeTrue();
})->with(['su-e-giu', 'k-bar-grill']);

it('loads no application class in the migration', function (): void {
    expect(File::get(database_path('migrations/0001_01_01_000017_import_first_menus.php')))->not->toContain('App\\');
});

it('computes additions, changes and retirements, and keeps the past meals', function (): void {
    [$user, $mate] = User::factory()->count(2)->create()->all();
    $known = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'VEGETARIENNE']);
    $gone = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'Reine']);
    $meal = mealOf(crewOf($user, $mate), [$user, $mate], ['place_id' => $this->place->id]);
    eat($meal, [$user], $known);
    eat($meal, [$mate], $gone);

    expect(importCard(cardWith([dishNamed('Végétarienne', 2000), dishNamed('Royale')])))->toBe([1, 1, 1])
        ->and($known->refresh()->only('name', 'sizes'))->toBe(['name' => 'Végétarienne', 'sizes' => [['label' => null, 'price' => 2000]]])
        ->and($gone->refresh()->is_retired)->toBeTrue()
        ->and($meal->eatings()->pluck('price', 'menu_item_id')->all())->toEqual([$known->id => 10000, $gone->id => 10000]);
});

it('changes nothing when replayed', function (): void {
    $card = MenuCard::fromArray(File::json(cardFile('k-bar-grill')));

    expect(importCard($card))->toBe([84, 0, 0]);
    $stamps = MenuItem::orderBy('id')->pluck('sync_xid', 'id')->all();
    expect(importCard($card))->toBe([0, 0, 0])->and(MenuItem::orderBy('id')->pluck('sync_xid', 'id')->all())->toBe($stamps);
});

it('brings a retired dish back, unless one of the same name is on the card', function (): void {
    $old = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'Reine', 'is_retired' => true]);
    importCard(cardWith([dishNamed('Reine')]));
    expect($old->refresh()->is_retired)->toBeFalse();

    $older = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'Reine', 'is_retired' => true]);
    expect(importCard(cardWith([dishNamed('Reine')])))->toBe([0, 0, 0])->and($older->refresh()->is_retired)->toBeTrue();
});

it('counts a dish as its line says, then its section, then its category', function (): void {
    $items = [[...dishNamed('Reine'), 'isCounted' => true], dishNamed('Royale')];
    importCard(cardWith($items, ['isCounted' => false]));
    expect(MenuItem::pluck('is_counted', 'name')->all())->toEqual(['Reine' => true, 'Royale' => false]);

    importCard(cardWith([dishNamed('Royale')], ['category' => 'drink']));
    expect(MenuItem::where('name', 'Royale')->sole()->is_counted)->toBeFalse();
});

it('refuses an invalid card', function (array $items): void {
    expect(fn () => cardWith($items))->toThrow(ValidationException::class);
})->with([
    'empty' => [[]],
    'same dish twice' => [[dishNamed('Végé'), dishNamed('VEGE')]],
    'no price list' => [[['name' => 'Reine']]],
    'price as text' => [[['name' => 'Reine', 'prices' => [['label' => null, 'price' => '1000']]]]],
    'unnamed sizes' => [[['name' => 'Reine', 'prices' => [['price' => 1], ['price' => 2]]]]],
    'unknown tag' => [[[...dishNamed('Reine'), 'tags' => ['halal']]]],
]);

it('refuses the card of a place that serves nothing', function (): void {
    $this->place = Place::where('type', 'spot')->firstOrFail();

    expect(fn () => importCard(cardWith([dishNamed('Reine')])))->toThrow(PlaceIsSpot::class);
});

it('shows the changes without writing them', function (): void {
    $known = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'Romana']);
    MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'Reine']);

    $this->artisan('menu:import', ['file' => cardFile('su-e-giu'), '--dry-run' => true])
        ->expectsOutputToContain('+ Marinara')->expectsOutputToContain('~ Romana : ')->expectsOutputToContain('- Reine')
        ->expectsOutputToContain('Su e Giù : 129 ajouts, 1 changements, 0 déplacés, 1 retraits.')
        ->expectsOutputToContain('rien n\'est écrit')->assertSuccessful();

    expect(MenuItem::count())->toBe(2)->and($known->refresh()->sizes[0]['price'])->toBe(10000);
});

it('finds the place of a card by its name and position', function (): void {
    $this->artisan('menu:import', ['file' => cardFile('k-bar-grill')])->assertSuccessful();

    expect(Place::where('name', 'K-Bar Grill')->sole()->id)->toBe(MenuItem::firstOrFail()->place_id);
});

it('needs a chosen place when the card matches none', function (): void {
    Place::where('name', 'K-Bar Grill')->delete();
    $this->artisan('menu:import', ['file' => cardFile('k-bar-grill')])
        ->expectsOutputToContain('Ce lieu est introuvable.')->assertFailed();
    expect(MenuItem::count())->toBe(0);

    $this->artisan('menu:import', ['file' => cardFile('k-bar-grill'), '--place' => $this->place->id])->assertSuccessful();
    expect(MenuItem::where('place_id', $this->place->id)->count())->toBe(84);
});

it('refuses an unreadable file', function (string $path): void {
    $this->artisan('menu:import', ['file' => $path])->assertFailed();
})->with(['missing' => ['/nulle-part.json'], 'not JSON' => [__FILE__]]);
