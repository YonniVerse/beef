<?php

declare(strict_types=1);

namespace App\Http\Controllers;

use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\ListContributions;
use App\Domain\Crews\Models\Crew;
use App\Domain\Places\Contracts\PlacePhotoStorage;
use App\Domain\Places\Models\Place;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Inertia\Inertia;
use Inertia\Response;

final class AdminController extends Controller
{
    public function dashboard(): RedirectResponse
    {
        return to_route('admin.cards');
    }

    public function page(
        Request $request,
        string $page,
        PlacePhotoStorage $photoStorage,
        ListContributions $listContributions,
    ): Response {
        abort_unless(in_array($page, ['places', 'accounts', 'crews', 'community'], true), 404);

        $component = ['places' => 'Places', 'accounts' => 'Accounts', 'crews' => 'Crews', 'community' => 'Community'][$page];
        $filter = $request->string('filter')->toString();
        $filter = in_array($filter, ListContributions::FILTERS, true) ? $filter : 'all';

        return Inertia::render($component, [
            'page' => $page,
            'filter' => $filter,
            'contributions' => $page === 'community'
                ? $listContributions->handle($filter, max(1, $request->integer('page', 1)))->toArray()
                : null,
            'places' => $page === 'places'
                ? Place::query()->select(['id', 'name', 'type', 'address', 'aliases', 'latitude', 'longitude', 'phone', 'opening_hours', 'is_closed', 'photo_public_id', 'photo_version', 'photo_format', 'photo_credit'])->withExists('menuItems')->orderBy('name')->get()->map(
                    fn (Place $place): array => [
                        ...$place->toArray(),
                        'photo_url' => $place->photo_public_id === null || $place->photo_version === null || $place->photo_format === null
                            ? null : $photoStorage->placeUrl($place->photo_public_id, $place->photo_version, $place->photo_format),
                        'photo_thumbnail_url' => $place->photo_public_id === null || $place->photo_version === null || $place->photo_format === null
                            ? null : $photoStorage->placeThumbnailUrl($place->photo_public_id, $place->photo_version, $place->photo_format),
                    ],
                )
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
