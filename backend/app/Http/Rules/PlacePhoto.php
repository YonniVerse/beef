<?php

declare(strict_types=1);

namespace App\Http\Rules;

use Closure;
use Illuminate\Contracts\Validation\ValidationRule;
use Illuminate\Http\UploadedFile;

final class PlacePhoto implements ValidationRule
{
    public function validate(string $attribute, mixed $value, Closure $fail): void
    {
        if (! $value instanceof UploadedFile || ! in_array($value->getMimeType(), ['image/jpeg', 'image/webp'], true)) {
            $fail('La photo doit être une image JPEG ou WebP.');

            return;
        }

        $contents = $value->get();
        $size = is_string($contents) ? @getimagesizefromstring($contents) : false;
        if ($size === false) {
            $fail('La photo est invalide.');

            return;
        }

        if ($size[0] > 4000 || $size[1] > 4000) {
            $fail('La photo ne peut pas dépasser 4000 pixels de côté.');
        }
    }
}
