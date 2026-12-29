<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Meal;
use App\Domain\Meals\Models\MealDishEater;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Meal */
final class MealResource extends JsonResource
{
    public const RELATIONS = ['participants.membership', 'eatings', 'ratings', 'photos'];

    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $this->resource->loadMissing(self::RELATIONS);
        /** @var User $reader */
        $reader = $request->user();

        return [
            'id' => $this->id,
            'authorId' => $this->author_id,
            'placeId' => $this->place_id,
            'eatenAt' => $this->eaten_at->toIso8601String(),
            'mode' => $this->mode->value,
            'proofType' => $this->proof_type->value,
            'waitMinutes' => $this->wait_minutes,
            'packagingFee' => $this->packaging_fee,
            'deliveryFee' => $this->delivery_fee,
            'eatenAtPlaceId' => $this->eaten_at_place_id,
            'participants' => $this->participants->map(fn (User $user): array => [
                'id' => $user->id, 'name' => $user->name, 'avatarUrl' => $this->photoOf($user),
                'filledById' => $this->resource->filledById($user->id),
                'dishes' => $this->dishesOf($user->id),
            ])->all(),
            'photos' => $this->photos->map(fn (Photo $photo): array => PhotoResource::make($photo)->toArray($request))->all(),
            'isRevealed' => $this->resource->isRevealed(),
            'revealsAt' => $this->resource->revealsAt()->toIso8601String(),
            'ratedUserIds' => $this->resource->completeRatings()->pluck('user_id')->all(),
            'ratings' => $this->resource->ratingsVisibleTo($reader->id)->map(fn (Rating $rating): array => [
                'userId' => $rating->user_id,
                ...$rating->only([...Rating::CRITERIA, 'comment']),
                // Les goûts suivent la note : jamais visibles sans elle.
                'tastes' => $this->tastesOf($rating->user_id),
            ])->all(),
        ];
    }

    /** Après un départ, l'ancienne bande ne voit plus la photo. */
    private function photoOf(User $user): ?string
    {
        return $user->membership?->crew_id === $this->crew_id ? ProfilePhotoUrl::of($user) : null;
    }

    /** @return list<array{menuItemId: string, sizeLabel: string|null, price: int|null, sharedWith: list<string>}> */
    private function dishesOf(string $userId): array
    {
        return array_values($this->eatings->where('user_id', $userId)->map(fn (MealDishEater $eating): array => [
            'menuItemId' => $eating->menu_item_id, 'sizeLabel' => $eating->size_label, 'price' => $eating->price,
            'sharedWith' => $this->resource->companionsOf($userId, $eating->menu_item_id),
        ])->all());
    }

    /** @return list<array{menuItemId: string, score: int|null}> */
    private function tastesOf(string $userId): array
    {
        return array_values($this->eatings->where('user_id', $userId)->whereNotNull('taste')->map(
            fn (MealDishEater $eating): array => ['menuItemId' => $eating->menu_item_id, 'score' => $eating->taste],
        )->all());
    }
}
