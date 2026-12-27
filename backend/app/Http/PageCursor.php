<?php

declare(strict_types=1);

namespace App\Http;

use App\Domain\Shared\Exceptions\InvalidCursor;
use Illuminate\Http\Request;
use Illuminate\Pagination\Cursor;
use Illuminate\Support\Facades\Validator;

/** Laravel ignore un curseur illisible et laisse passer des valeurs que PostgreSQL refuserait. */
final class PageCursor
{
    public const DATE = ['required', 'date_format:Y-m-d H:i:s', 'after_or_equal:2000-01-01'];

    public const ID = ['required', 'uuid'];

    /** @param array<string, list<string>> $rules règles de chaque colonne du tri */
    public static function from(Request $request, array $rules): ?Cursor
    {
        $encoded = $request->query('cursor');

        if ($encoded === null) {
            return null;
        }

        $cursor = is_string($encoded) ? Cursor::fromEncoded($encoded) : null;
        $position = $cursor?->toArray() ?? [];

        foreach ($rules as $column => $rule) {
            if (Validator::make(['value' => $position[$column] ?? null], ['value' => $rule])->fails()) {
                throw new InvalidCursor;
            }
        }

        return $cursor;
    }
}
