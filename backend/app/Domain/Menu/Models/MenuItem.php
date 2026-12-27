<?php

declare(strict_types=1);

namespace App\Domain\Menu\Models;

use App\Domain\Menu\Enums\MenuCategory;
use App\Domain\Shared\NameKey;
use Database\Factories\MenuItemFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Hidden;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Casts\Attribute;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $place_id
 * @property string|null $author_id
 * @property string $name
 * @property MenuCategory $category
 * @property int|null $price
 * @property string|null $ingredients
 * @property bool $is_retired
 */
#[Fillable(['id', 'place_id', 'author_id', 'name', 'category', 'price', 'ingredients', 'is_retired'])]
#[Hidden(['author_id'])]
#[UseFactory(MenuItemFactory::class)]
final class MenuItem extends Model
{
    /** @use HasFactory<MenuItemFactory> */
    use HasFactory, HasUuids;

    protected $attributes = ['price' => null, 'ingredients' => null, 'is_retired' => false];

    /** @return Attribute<string, string> */
    protected function name(): Attribute
    {
        return Attribute::set(fn (string $name): array => ['name' => $name, 'name_key' => NameKey::of($name)]);
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return ['category' => MenuCategory::class, 'price' => 'integer', 'is_retired' => 'boolean'];
    }
}
