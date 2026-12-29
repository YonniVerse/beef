<?php

declare(strict_types=1);

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

final class RejectLargeApiRequests
{
    private const MAX_BYTES = 262_144;

    public function handle(Request $request, Closure $next): Response
    {
        if ($request->is('api/*') && $this->size($request) > self::MAX_BYTES) {
            return response()->json([
                'code' => 'request_too_large',
                'message' => __('errors.request_too_large'),
            ], 413);
        }

        return $next($request);
    }

    private function size(Request $request): int
    {
        $length = $request->headers->get('Content-Length');

        return is_numeric($length) ? (int) $length : strlen($request->getContent());
    }
}
