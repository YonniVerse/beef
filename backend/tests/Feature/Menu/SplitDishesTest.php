<?php

declare(strict_types=1);

use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;

beforeEach(function (): void {
    $this->place = Place::factory()->create();
    $this->tacos = MenuItem::factory()->create([
        'place_id' => $this->place->id, 'name' => 'Tacos poulet ou zébu', 'section' => 'Tacos', 'position' => 7,
        'sizes' => [['label' => null, 'price' => 12000]],
    ]);
});

function splitDishes(): void
{
    (require database_path('migrations/0001_01_01_000027_split_dishes_with_a_choice.php'))->up();
}

it('splits a dish that hides a choice, and keeps the old one for its meals', function (): void {
    splitDishes();
    splitDishes();

    $dishes = MenuItem::where('place_id', $this->place->id)->where('is_retired', false)->orderBy('name')->get();

    expect($dishes->pluck('name')->all())->toBe(['Tacos poulet', 'Tacos zébu'])
        ->and($dishes->every(fn (MenuItem $dish): bool => $dish->position === 7 && $dish->section === 'Tacos'
            && $dish->sizes === [['label' => null, 'price' => 12000]]))->toBeTrue()
        ->and($this->tacos->refresh()->is_retired)->toBeTrue();
});

it('keeps the dish a member already added', function (): void {
    $theirs = MenuItem::factory()->create(['place_id' => $this->place->id, 'name' => 'tacos POULET']);

    splitDishes();

    $names = MenuItem::where('place_id', $this->place->id)->where('is_retired', false)->pluck('name', 'id');
    expect($names)->toHaveCount(2)->and($names[$theirs->id])->toBe('tacos POULET');
});

it('leaves no choice in the first menus', function (): void {
    expect(MenuItem::whereKeyNot($this->tacos->id)->where('is_retired', false)->where('name', '~*', '\mou\M')->pluck('name')->all())->toBe([]);
});
