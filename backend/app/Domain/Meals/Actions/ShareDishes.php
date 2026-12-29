<?php

declare(strict_types=1);

namespace App\Domain\Meals\Actions;

use App\Domain\Meals\Data\DishChoice;
use App\Domain\Meals\Exceptions\MealRevealed;
use App\Domain\Meals\Models\Meal;
use Illuminate\Support\Str;

/** Relie les personnes qui ont mangé dans la même assiette. La dernière déclaration l'emporte, sans toucher aux plats confirmés. */
final class ShareDishes
{
    public function __construct(private readonly ReplaceDishes $replaceDishes) {}

    /** @param list<DishChoice> $choices plats de `$eaterId`, déjà écrits ; ceux sans `sharedWith` gardent leur partage */
    public function handle(Meal $meal, string $eaterId, string $senderId, array $choices, bool $isOpen): void
    {
        foreach ($choices as $choice) {
            $dish = $meal->dishesOf($eaterId)[$choice->menuItemId] ?? null;
            if ($choice->sharedWith === null || $dish === null) {
                continue;
            }

            $former = $meal->companionsOf($eaterId, $choice->menuItemId);
            $wanted = $this->companions($meal, $eaterId, $choice);
            sort($wanted);
            if ($wanted === $former) {
                continue;
            }
            if (! $isOpen) {
                throw new MealRevealed;
            }

            $this->release($meal, $senderId, $choice->menuItemId, array_values(array_diff($former, $wanted)));
            $joined = array_filter($wanted, fn (string $id): bool => $this->join($meal, $id, $senderId, $choice->menuItemId, $dish));
            $this->link($meal, $choice->menuItemId, $eaterId, array_values($joined));
        }
    }

    /**
     * Une personne partie du repas s'ignore : l'envoi a pu être préparé hors ligne. En rejoignant une assiette déjà partagée, on
     * la partage avec tous ceux qui en mangent.
     *
     * @return list<string>
     */
    private function companions(Meal $meal, string $eaterId, DishChoice $choice): array
    {
        $ids = array_intersect($choice->sharedWith ?? [], $meal->participantIds());
        foreach ($ids as $id) {
            $others = $meal->companionsOf($id, $choice->menuItemId);
            if (! in_array($eaterId, $others, true)) {
                $ids = [...$ids, ...$others];
            }
        }

        return array_values(array_diff(array_unique($ids), [$eaterId]));
    }

    /**
     * Le plat ajouté pour une personne repart avec elle, sauf si elle l'a confirmé.
     *
     * @param  list<string>  $ids
     */
    private function release(Meal $meal, string $senderId, string $menuItemId, array $ids): void
    {
        foreach ($ids as $id) {
            if ($id === $senderId || $meal->filledById($id) !== $senderId || ! $meal->acceptsDishes($id, $senderId)) {
                continue;
            }
            $kept = array_diff_key($meal->dishesOf($id), [$menuItemId => true]);
            $this->replaceDishes->handle($meal, $id, $kept, $kept === [] ? null : $senderId);
        }
    }

    /** @param array{size_label: string|null, price: int|null} $dish */
    private function join(Meal $meal, string $userId, string $senderId, string $menuItemId, array $dish): bool
    {
        $dishes = $meal->dishesOf($userId);
        $eaten = $dishes[$menuItemId] ?? null;
        if ($eaten !== null && $eaten['size_label'] === $dish['size_label']) {
            return true;
        }
        if (! $meal->acceptsDishes($userId, $senderId)) {
            return false;
        }

        $this->replaceDishes->handle($meal, $userId, [...$dishes, $menuItemId => $dish], $senderId);

        return true;
    }

    /** @param list<string> $companionIds */
    private function link(Meal $meal, string $menuItemId, string $eaterId, array $companionIds): void
    {
        $meal->eatings()->where('menu_item_id', $menuItemId)->whereIn('user_id', [$eaterId, ...$companionIds])
            ->update(['shared_id' => $companionIds === [] ? null : (string) Str::uuid7()]);
        $meal->unsetRelation('eatings');
    }
}
