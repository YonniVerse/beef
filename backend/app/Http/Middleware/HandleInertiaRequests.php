<?php

declare(strict_types=1);

namespace App\Http\Middleware;

use App\Domain\Places\Models\Place;
use Illuminate\Http\Request;
use Inertia\Middleware;

final class HandleInertiaRequests extends Middleware
{
    public function version(Request $request): string
    {
        $manifest = public_path('build/manifest.json');

        $version = is_file($manifest) ? hash_file('xxh128', $manifest) : false;

        if (is_string($version)) {
            return $version;
        }

        return parent::version($request) ?? 'admin-missing-manifest';
    }

    public function rootView(Request $request): string
    {
        return 'app';
    }

    /** @return array<string, mixed> */
    public function share(Request $request): array
    {
        return [
            ...parent::share($request),
            'auth' => ['user' => $request->user('web')?->only(['id', 'name', 'email'])],
            'flash' => [
                'success' => $request->session()->get('success'),
                'error' => $request->session()->get('error'),
            ],
            'pendingCount' => $request->user('web') === null ? 0 : Place::query()->where('is_pending', true)->count(),
        ];
    }
}
