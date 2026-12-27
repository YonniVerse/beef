<?php

declare(strict_types=1);

namespace App\Domain\Photos\Models;

use Database\Factories\PhotoFactory;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\UseFactory;
use Illuminate\Database\Eloquent\Concerns\HasUuids;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

/**
 * @property string $id
 * @property string $meal_id
 * @property string $author_id
 * @property string $public_id
 * @property int $version
 * @property string $format
 */
#[Fillable(['meal_id', 'author_id', 'public_id', 'version', 'format'])]
#[UseFactory(PhotoFactory::class)]
final class Photo extends Model
{
    /** @use HasFactory<PhotoFactory> */
    use HasFactory, HasUuids;

    public const MAXIMUM_PER_MEAL = 20;

    /** Le préfixe lie l'envoi au repas et à la personne qui l'a demandé. */
    public static function publicIdPrefix(string $mealId, string $authorId): string
    {
        return "beef/meals/$mealId/$authorId/";
    }
}
