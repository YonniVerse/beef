<?php

declare(strict_types=1);

namespace App\Domain\Menu\Data;

use App\Domain\Menu\Enums\DietTag;
use App\Domain\Menu\Enums\MenuCategory;
use App\Domain\Shared\NameKey;
use Illuminate\Support\Facades\Validator;
use Illuminate\Support\Str;
use Illuminate\Validation\Rule;
use Illuminate\Validation\ValidationException;

/**
 * Carte entière d'un lieu, lue dans un fichier et vérifiée.
 *
 * @phpstan-type CardPlace array{name: string, osmId?: ?string, address?: ?string, latitude?: float|int|null, longitude?: float|int|null}
 * @phpstan-type CardItem array{name: string, prices: list<array{label?: ?string, price: ?int}>, ingredients?: ?string, note?: ?string, tags?: list<string>, isCounted?: bool}
 * @phpstan-type CardSection array{name: string, category: string, isCounted?: bool, items: list<CardItem>}
 */
final readonly class MenuCard
{
    /** @param array<string, array<string, mixed>> $dishes champs de chaque plat sous leur nom en base, par nom normalisé */
    private function __construct(
        public string $placeName,
        public ?string $osmId,
        public ?string $address,
        public ?float $latitude,
        public ?float $longitude,
        public array $dishes,
    ) {}

    /**
     * @param  array<mixed>  $content
     *
     * @throws ValidationException
     */
    public static function fromArray(array $content): self
    {
        /** @var array{place: CardPlace, sections: list<CardSection>} $card */
        $card = Validator::make($content, self::rules())->validate();
        $place = $card['place'];

        return new self(
            Str::squish($place['name']),
            $place['osmId'] ?? null,
            DishFields::text($place['address'] ?? null),
            isset($place['latitude']) ? (float) $place['latitude'] : null,
            isset($place['longitude']) ? (float) $place['longitude'] : null,
            self::dishes($card['sections']),
        );
    }

    /**
     * @param  list<CardSection>  $sections
     * @return array<string, array<string, mixed>>
     */
    private static function dishes(array $sections): array
    {
        $dishes = [];

        foreach ($sections as $section) {
            foreach ($section['items'] as $item) {
                $key = NameKey::of($item['name']);

                if (isset($dishes[$key])) {
                    throw ValidationException::withMessages(['sections' => __('errors.duplicate_dish', ['name' => $item['name']])]);
                }

                $dishes[$key] = self::dish($section, $item, count($dishes));
            }
        }

        return $dishes;
    }

    /** @return array<string, list<mixed>> */
    private static function rules(): array
    {
        $dishRules = DishFields::rules('sections.*.items.*.', 'prices');

        return [
            'place.name' => ['required', 'string', 'max:80'],
            'place.osmId' => ['nullable', 'string', 'max:40'],
            'place.address' => ['nullable', 'string', 'max:160'],
            'place.latitude' => ['nullable', 'required_with:place.longitude', 'numeric', 'between:-90,90'],
            'place.longitude' => ['nullable', 'required_with:place.latitude', 'numeric', 'between:-180,180'],
            'currency' => ['required', 'in:MGA'],
            'sections' => ['required', 'array', 'list', 'max:60'],
            'sections.*.name' => DishFields::NAME,
            'sections.*.category' => ['required', Rule::enum(MenuCategory::class)],
            'sections.*.isCounted' => ['boolean:strict'],
            'sections.*.items' => ['required', 'array', 'list', 'max:200'],
            'sections.*.items.*.name' => DishFields::NAME,
            'sections.*.items.*.isCounted' => ['boolean:strict'],
            ...$dishRules,
            'sections.*.items.*.prices' => ['required', ...$dishRules['sections.*.items.*.prices']],
            'sections.*.items.*.tags.*' => [Rule::in(array_keys(DietTag::byCardLabel()))],
        ];
    }

    /**
     * Ce que le fichier ne dit pas est vide : il décrit la carte entière.
     *
     * @param  CardSection  $section
     * @param  CardItem  $item
     * @return array<string, mixed>
     */
    private static function dish(array $section, array $item, int $position): array
    {
        $tags = array_map(fn (string $label): string => DietTag::byCardLabel()[$label], $item['tags'] ?? []);

        return [
            'name' => Str::squish($item['name']),
            'category' => $section['category'],
            'sizes' => DishFields::sizes($item['prices']),
            'ingredients' => DishFields::text($item['ingredients'] ?? null),
            'section' => Str::squish($section['name']),
            'position' => $position,
            'tags' => array_values(array_unique($tags)),
            'note' => DishFields::text($item['note'] ?? null),
            'is_counted' => $item['isCounted'] ?? $section['isCounted']
                ?? MenuCategory::from($section['category'])->isCountedByDefault(),
            'is_retired' => false,
        ];
    }
}
