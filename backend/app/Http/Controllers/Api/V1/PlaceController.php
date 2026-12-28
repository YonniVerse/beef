<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Places\Actions\AddFavorite;
use App\Domain\Places\Actions\AddPlace;
use App\Domain\Places\Actions\RemoveFavorite;
use App\Domain\Places\Actions\UpdatePlace;
use App\Domain\Places\Models\Place;
use App\Http\Controllers\Controller;
use App\Http\PageCursor;
use App\Http\Requests\AddPlaceRequest;
use App\Http\Requests\UpdatePlaceRequest;
use App\Http\Resources\CursorPage;
use App\Http\Resources\PlaceResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Http\Response;

// Les lieux sont communs à toutes les bandes : être connecté suffit.
final class PlaceController extends Controller
{
    private const PAGE_SIZE = 50;

    public function index(Request $request, #[CurrentUser] User $user): JsonResponse
    {
        $cursor = PageCursor::from($request, ['id' => PageCursor::ID]);
        $crewId = CrewMember::where('user_id', $user->id)->value('crew_id');
        $query = Place::query()->accessibleToCrew(is_string($crewId) ? $crewId : null)
            ->where('is_hidden', false)->orderBy('id');

        return CursorPage::respond(PlaceResource::class, $query->cursorPaginate(self::PAGE_SIZE, cursor: $cursor));
    }

    public function store(AddPlaceRequest $request, AddPlace $add, #[CurrentUser] User $user): PlaceResource
    {
        return PlaceResource::make($add->handle($user, $request->place()));
    }

    public function update(UpdatePlaceRequest $request, string $place, UpdatePlace $update, #[CurrentUser] User $user): PlaceResource
    {
        return PlaceResource::make($update->handle($user, $place, $request->validated()));
    }

    public function addFavorite(string $place, AddFavorite $add, #[CurrentUser] User $user): Response
    {
        $add->handle($user, $place);

        return response()->noContent();
    }

    public function removeFavorite(string $place, RemoveFavorite $remove, #[CurrentUser] User $user): Response
    {
        $remove->handle($user, $place);

        return response()->noContent();
    }
}
