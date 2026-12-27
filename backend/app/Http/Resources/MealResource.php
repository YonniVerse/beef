<?php

declare(strict_types=1);

namespace App\Http\Resources;

use App\Domain\Accounts\Models\User;
use App\Domain\Meals\Models\Dish;
use App\Domain\Meals\Models\Meal;
use App\Domain\Photos\Models\Photo;
use App\Domain\Ratings\Models\Rating;
use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

/** @mixin Meal */
final class MealResource extends JsonResource
{
    public const RELATIONS = ['participants', 'dishes', 'ratings', 'photos'];

    /** @return array<string, mixed> */
    public function toArray(Request $request): array
    {
        $this->resource->loadMissing(self::RELATIONS);
        /** @var User $reader */
        $reader = $request->user();

        return [
            'id' => $this->id,
            'placeId' => $this->place_id,
            'eatenAt' => $this->eaten_at->toIso8601String(),
            'mode' => $this->mode->value,
            'proofType' => $this->proof_type->value,
            'participants' => $this->participants->map(fn (User $user): array => [
                'id' => $user->id, 'name' => $user->name, 'avatarUrl' => $user->avatar_url,
            ])->all(),
            'dishes' => $this->dishes->map(fn (Dish $dish): array => $dish->only('name', 'price'))->all(),
            'photos' => $this->photos->map(fn (Photo $photo): array => PhotoResource::make($photo)->toArray($request))->all(),
            'isRevealed' => $this->resource->isRevealed(),
            'revealsAt' => $this->resource->revealsAt()->toIso8601String(),
            'ratedUserIds' => $this->ratings->pluck('user_id')->all(),
            'ratings' => $this->resource->ratingsVisibleTo($reader->id)->map(fn (Rating $rating): array => [
                'userId' => $rating->user_id,
                ...$rating->only([...Rating::CRITERIA, 'comment']),
            ])->all(),
        ];
    }
}
