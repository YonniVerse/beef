<?php

declare(strict_types=1);

namespace App\Domain\Menu\Rules;

use App\Domain\Shared\NameKey;
use Closure;
use Illuminate\Contracts\Validation\ValidationRule;

/** Dès qu'un plat a plusieurs tailles, chacune porte un nom différent. */
final class DistinctSizes implements ValidationRule
{
    public function validate(string $attribute, mixed $value, Closure $fail): void
    {
        if (! is_array($value) || count($value) < 2) {
            return;
        }

        $keys = array_map(fn (mixed $size): string => NameKey::of((string) $this->label($size)), $value);

        if (in_array('', $keys, true) || count(array_unique($keys)) !== count($keys)) {
            $fail('validation.distinct')->translate();
        }
    }

    // Un nom qui n'est pas un texte est déjà refusé par la règle du champ.
    private function label(mixed $size): ?string
    {
        $label = is_array($size) ? ($size['label'] ?? null) : null;

        return is_string($label) ? $label : null;
    }
}
