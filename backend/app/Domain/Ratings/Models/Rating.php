<?php

declare(strict_types=1);

namespace App\Domain\Ratings\Models;

use Database\Factories\RatingFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $meal_id
 * @property string $user_id
 * @property int $taste
 * @property int $quantity
 * @property int $price
 * @property int|null $ambiance
 * @property int|null $welcome
 * @property int|null $delivery
 * @property string|null $comment
 */
#[Fillable(['meal_id', 'user_id', 'taste', 'quantity', 'price', 'ambiance', 'welcome', 'delivery', 'comment'])]
#[UseFactory(RatingFactory::class)]
final class Rating extends Model
{
    /** @use HasFactory<RatingFactory> */
    use HasFactory, HasUuids;

    public const CRITERIA = ['taste', 'quantity', 'price', 'ambiance', 'welcome', 'delivery'];

    /** @return array<string, string> */
    protected function casts(): array
    {
        return array_fill_keys(self::CRITERIA, 'integer');
    }
}
