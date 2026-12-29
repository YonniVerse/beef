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
use Illuminate\Support\Carbon;

/**
 * @property string $id
 * @property string $place_id
 * @property string|null $author_id
 * @property string|null $author_key
 * @property string $name
 * @property MenuCategory $category
 * @property list<array{label: ?string, price: ?int}> $sizes jamais vide ; nom nul s'il n'y a qu'une taille
 * @property string|null $ingredients
 * @property string|null $section titre imprimé sur la carte
 * @property int $position rang du plat sur la carte ; une section se place au rang de son premier plat
 * @property list<string> $tags valeurs de DietTag
 * @property string|null $note
 * @property bool $is_counted compte dans la progression
 * @property bool $is_retired
 * @property bool $is_from_community
 * @property Carbon|null $price_changed_at
 */
#[Fillable([
    'id', 'place_id', 'author_id', 'author_key', 'name', 'category', 'sizes', 'ingredients', 'section', 'position', 'tags', 'note', 'is_counted',
    'is_retired', 'is_from_community', 'price_changed_at',
])]
#[Hidden(['author_id', 'author_key'])]
#[UseFactory(MenuItemFactory::class)]
final class MenuItem extends Model
{
    /** @use HasFactory<MenuItemFactory> */
    use HasFactory, HasUuids;

    protected $attributes = [
        'sizes' => '[{"label":null,"price":null}]', 'ingredients' => null, 'section' => null, 'position' => 0, 'tags' => '[]',
        'note' => null, 'is_counted' => true, 'is_retired' => false, 'is_from_community' => false,
        'price_changed_at' => null,
    ];

    /** Rang d'un plat ajouté au bout de la carte. */
    public static function nextPosition(string $placeId): int
    {
        return 1 + (int) (self::where('place_id', $placeId)->max('position') ?? -1);
    }

    /** @return array{label: ?string, price: ?int}|null rien si la taille est inconnue ou reste à préciser */
    public function findSize(?string $label): ?array
    {
        if ($label === null) {
            return count($this->sizes) === 1 ? $this->sizes[0] : null;
        }

        return array_find($this->sizes, fn (array $size): bool => $size['label'] === $label);
    }

    /** @return Attribute<string, string> */
    protected function name(): Attribute
    {
        return Attribute::set(fn (string $name): array => ['name' => $name, 'name_key' => NameKey::of($name)]);
    }

    /** @return array<string, string> */
    protected function casts(): array
    {
        return [
            'category' => MenuCategory::class, 'sizes' => 'array', 'position' => 'integer', 'tags' => 'array',
            'is_counted' => 'boolean', 'is_retired' => 'boolean', 'is_from_community' => 'boolean',
            'price_changed_at' => 'datetime',
        ];
    }
}
