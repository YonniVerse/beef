<?php

declare(strict_types=1);

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Support\Facades\DB;

it('keeps the shares already recorded', function (): void {
    [$author, $rater, $silent, $absent] = User::factory()->count(4)->create()->all();
    $meal = mealOf(crewOf($author, $rater, $silent, $absent), [$author, $rater, $silent]);
    $item = MenuItem::factory()->create();
    Rating::factory()->create(['meal_id' => $meal->id, 'user_id' => $rater->id]);
    $migration = require database_path('migrations/0001_01_01_000018_fill_meals_together.php');

    $migration->down();
    DB::table('meal_dishes')->insert(['meal_id' => $meal->id, 'menu_item_id' => $item->id, 'size_label' => 'GM', 'price' => 8000]);
    foreach ([$author, $rater, $silent] as $eater) {
        DB::table('meal_dish_eaters')->insert(['meal_id' => $meal->id, 'menu_item_id' => $item->id, 'user_id' => $eater->id, 'taste' => 4]);
    }
    $migration->up();

    $meal = $meal->fresh();
    expect($meal->eatings->map->only('size_label', 'price', 'taste')->unique()->values()->all())
        ->toBe([['size_label' => 'GM', 'price' => 8000, 'taste' => 4]])->and($meal->eatings)->toHaveCount(3)
        ->and($meal->filledById($author->id))->toBe($author->id)
        ->and($meal->filledById($rater->id))->toBe($rater->id)
        ->and($meal->filledById($silent->id))->toBe($author->id)
        ->and($meal->member_ids)->toEqualCanonicalizing([$author->id, $rater->id, $silent->id, $absent->id]);

    $migration->down();
    expect(DB::table('meal_dishes')->sole())->toMatchArray(['size_label' => 'GM', 'price' => 8000]);
});
