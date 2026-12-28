<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\Crew;
use App\Domain\Places\Models\Place;
use Illuminate\Http\RedirectResponse;
use Inertia\Inertia;
use Inertia\Response;

final class AdminController extends Controller
{
    public function dashboard(): RedirectResponse
    {
        return to_route('admin.cards');
    }

    public function page(string $page): Response
    {
        abort_unless(in_array($page, ['places', 'accounts', 'crews'], true), 404);

        $component = ['places' => 'Places', 'accounts' => 'Accounts', 'crews' => 'Crews'][$page];

        return Inertia::render($component, [
            'page' => $page,
            'places' => $page === 'places'
                ? Place::query()->select(['id', 'name', 'type', 'address', 'latitude', 'longitude'])->withExists('menuItems')->orderBy('name')->get()
                : [],
            'accounts' => $page === 'accounts'
                ? User::query()->select(['id', 'name', 'email', 'created_at'])->orderBy('name')->get()
                : [],
            'crews' => $page === 'crews'
                ? Crew::query()->select(['id', 'name'])->withCount('members')->with('members.user:id,name')->orderBy('name')->get()
                : [],
        ]);
    }
}
