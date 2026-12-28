<?php

declare(strict_types=1);

namespace App\Domain\Community\Actions;

use App\Domain\Community\Exceptions\ContributionAlreadyCancelled;
use App\Domain\Community\Exceptions\ContributionConflict;
use App\Domain\Community\Exceptions\ContributionNotFound;
use App\Domain\Community\Models\Contribution;
use App\Domain\Menu\Actions\CheckDishName;
use App\Domain\Menu\Exceptions\MenuItemAlreadyExists;
use App\Domain\Menu\Models\MenuItem;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

/** Remet l'ancienne valeur sous verrou, ou refuse si la valeur a bougé depuis. */
final class CancelContribution
{
    public function __construct(
        private readonly ContributionSnapshots $snapshots,
        private readonly CheckDishName $checkDishName,
    ) {}

    public function handle(string $contributionId): Contribution
    {
        $loaded = Str::isUuid($contributionId) ? Contribution::find($contributionId) : null;
        if ($loaded === null) {
            throw new ContributionNotFound;
        }

        return DB::transaction(function () use ($loaded): Contribution {
            $subject = $this->lockSubject($loaded);
            $contribution = Contribution::whereKey($loaded->id)->lockForUpdate()->first() ?? throw new ContributionNotFound;

            if ($contribution->cancelled_at !== null) {
                throw new ContributionAlreadyCancelled;
            }

            match ($contribution->kind) {
                'create' => $this->cancelCreation($subject),
                'update' => $this->cancelUpdate($contribution, $subject),
                'import' => $this->cancelImport($contribution, $subject),
                default => throw new ContributionConflict,
            };

            $contribution->update(['cancelled_at' => now()]);

            return $contribution;
        });
    }

    private function lockSubject(Contribution $contribution): Place|MenuItem
    {
        $subjectId = $contribution->subject_id;

        if ($contribution->subject_type === 'place') {
            return Place::lockForUpdate()->find($subjectId) ?? throw new ContributionConflict;
        }

        $placeId = MenuItem::whereKey($subjectId)->value('place_id');
        $place = is_string($placeId) ? Place::lockForUpdate()->find($placeId) : null;
        if ($place === null) {
            throw new ContributionConflict;
        }

        return MenuItem::whereKey($subjectId)->lockForUpdate()->first() ?? throw new ContributionConflict;
    }

    private function cancelCreation(Place|MenuItem $subject): void
    {
        $subject->fill($subject instanceof Place ? ['is_hidden' => true] : ['is_retired' => true]);
        $subject->save();
    }

    private function cancelUpdate(Contribution $contribution, Place|MenuItem $subject): void
    {
        $after = is_array($contribution->after) ? $contribution->after : [];
        $before = is_array($contribution->before) ? $contribution->before : [];
        $current = $subject instanceof Place ? $this->snapshots->place($subject) : $this->snapshots->menuItem($subject);
        $this->ensureMatches($current, $after);

        $subject->fill($before);
        if ($subject instanceof Place) {
            if ($subject->isDirty('type') && ! $subject->type->servesFood() && $this->placeIsInUse($subject->id)) {
                throw new ContributionConflict;
            }
        } elseif (! $subject->is_retired) {
            $this->checkName($subject);
        }

        $subject->save();
    }

    private function cancelImport(Contribution $contribution, Place|MenuItem $place): void
    {
        if (! $place instanceof Place) {
            throw new ContributionConflict;
        }

        $after = is_array($contribution->after) ? $contribution->after : [];
        $before = is_array($contribution->before) ? $contribution->before : [];
        /** @var array<string, mixed> $before */
        /** @var array<int, array<string, mixed>> $changedBefore */
        $changedBefore = is_array($before['changed'] ?? null) ? $before['changed'] : [];
        $previousChanges = collect($changedBefore)->keyBy('id');

        foreach ($after['added'] ?? [] as $entry) {
            $item = $this->lockedItem((string) ($entry['id'] ?? ''));
            $item->fill(['is_retired' => true])->save();
        }

        foreach ($after['changed'] ?? [] as $entry) {
            $item = $this->lockedItem((string) ($entry['id'] ?? ''));
            $this->ensureMatches($this->snapshots->menuItem($item), $entry['values'] ?? []);
            $old = $previousChanges->get($entry['id'] ?? null);
            $values = is_array($old) ? ($old['values'] ?? null) : null;
            if (! is_array($values)) {
                throw new ContributionConflict;
            }
            $item->fill($values);
            if (! $item->is_retired) {
                $this->checkName($item);
            }
            $item->save();
        }

        foreach ($after['retired'] ?? [] as $entry) {
            $item = $this->lockedItem((string) ($entry['id'] ?? ''));
            $this->ensureMatches($this->snapshots->menuItem($item), ['is_retired' => true]);
            $item->fill(['is_retired' => false]);
            $this->checkName($item);
            $item->save();
        }
    }

    private function lockedItem(string $itemId): MenuItem
    {
        return MenuItem::whereKey($itemId)->lockForUpdate()->first() ?? throw new ContributionConflict;
    }

    private function checkName(MenuItem $item): void
    {
        try {
            $this->checkDishName->handle($item->place_id, $item->name, $item->id);
        } catch (MenuItemAlreadyExists) {
            throw new ContributionConflict;
        }
    }

    /**
     * @param  array<string, mixed>  $current
     * @param  array<string, mixed>  $recorded
     */
    private function ensureMatches(array $current, array $recorded): void
    {
        foreach ($recorded as $field => $value) {
            if (! $this->snapshots->same($current[$field] ?? null, $value)) {
                throw new ContributionConflict;
            }
        }
    }

    private function placeIsInUse(string $placeId): bool
    {
        return array_any(
            ['menu_items', 'favorites', 'meals'],
            fn (string $table): bool => DB::table($table)->where('place_id', $placeId)->exists(),
        ) || DB::table('goals')->where('place_id', $placeId)->whereNull('removed_at')->exists();
    }
}
