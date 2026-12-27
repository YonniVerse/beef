<?php

declare(strict_types=1);

namespace App\Http\Resources;

use Illuminate\Contracts\Pagination\CursorPaginator;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Resources\Json\JsonResource;

final class CursorPage
{
    /**
     * @param  class-string<JsonResource>  $resource
     * @param  CursorPaginator<int, covariant \Illuminate\Database\Eloquent\Model>  $page
     */
    public static function respond(string $resource, CursorPaginator $page): JsonResponse
    {
        return response()->json([
            'data' => $resource::collection($page->items()),
            'nextCursor' => $page->nextCursor()?->encode(),
        ]);
    }
}
