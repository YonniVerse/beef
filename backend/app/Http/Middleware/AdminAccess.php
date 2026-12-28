<?php

declare(strict_types=1);

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

final class AdminAccess
{
    public function handle(Request $request, Closure $next): Response
    {
        $user = $request->user('web');
        $emails = config('admin.emails', []);
        $email = strtolower((string) $user?->email);

        if ($user === null || ! is_array($emails) || ! in_array($email, $emails, true)) {
            $request->session()->invalidate();

            return to_route('admin.login');
        }

        return $next($request);
    }
}
