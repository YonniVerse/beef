<?php

declare(strict_types=1);

namespace App\Domain\Community\Actions;

use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use BackedEnum;
use DateTimeInterface;
use Illuminate\Support\Carbon;

/** Photographie les seuls champs suivis, sous une forme comparable et restaurable. */
final class ContributionSnapshots
{
    // Pas l'image : l'ancienne est effacée du stockage, l'annulation rendrait une adresse morte.
    private const PLACE_FIELDS = [
        'name', 'address', 'type', 'aliases', 'latitude', 'longitude', 'phone', 'opening_hours', 'is_closed',
        'is_from_community', 'is_verified', 'is_hidden', 'is_pending', 'photo_credit',
    ];

    private const MENU_ITEM_FIELDS = [
        'name', 'category', 'sizes', 'ingredients', 'section', 'position', 'tags', 'note', 'is_counted',
        'is_retired', 'is_from_community', 'price_changed_at',
    ];

    /** @return array<string, mixed> */
    public function place(Place $place): array
    {
        return $this->fields($place, self::PLACE_FIELDS);
    }

    /** @return array<string, mixed> */
    public function menuItem(MenuItem $item): array
    {
        return $this->fields($item, self::MENU_ITEM_FIELDS);
    }

    /**
     * @param  array<string, mixed>  $values
     * @return array<string, mixed>
     */
    public function normalizeFields(array $values): array
    {
        $normalized = [];

        foreach ($values as $field => $value) {
            $normalized[$field] = $this->normalize($value);
        }

        return $normalized;
    }

    /**
     * @param  array<string, mixed>  $before
     * @param  array<string, mixed>  $after
     * @return array{0: array<string, mixed>, 1: array<string, mixed>}
     */
    public function diff(array $before, array $after): array
    {
        $changedBefore = [];
        $changedAfter = [];

        foreach ($after as $field => $value) {
            if (! $this->same($before[$field] ?? null, $value)) {
                $changedBefore[$field] = $before[$field] ?? null;
                $changedAfter[$field] = $value;
            }
        }

        return [$changedBefore, $changedAfter];
    }

    public function same(mixed $left, mixed $right): bool
    {
        return json_encode($this->canonical($left), JSON_THROW_ON_ERROR)
            === json_encode($this->canonical($right), JSON_THROW_ON_ERROR);
    }

    /**
     * @param  list<string>  $fields
     * @return array<string, mixed>
     */
    private function fields(Place|MenuItem $model, array $fields): array
    {
        $snapshot = [];

        foreach ($fields as $field) {
            $snapshot[$field] = $this->normalize($model->getAttribute($field));
        }

        return $snapshot;
    }

    private function normalize(mixed $value): mixed
    {
        if ($value instanceof BackedEnum) {
            return $value->value;
        }

        if ($value instanceof DateTimeInterface) {
            return Carbon::instance($value)->utc()->toIso8601String();
        }

        if (is_array($value)) {
            return array_map(fn (mixed $entry): mixed => $this->normalize($entry), $value);
        }

        return $value;
    }

    private function canonical(mixed $value): mixed
    {
        if (! is_array($value)) {
            return $value;
        }

        $normalized = array_map(fn (mixed $entry): mixed => $this->canonical($entry), $value);

        if (! array_is_list($normalized)) {
            ksort($normalized);
        }

        return $normalized;
    }
}
