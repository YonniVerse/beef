<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Places\Actions\AddPlace;
use App\Domain\Places\Actions\UpdatePlace;
use App\Domain\Places\Models\Place;
use App\Http\Controllers\Controller;
use App\Http\Requests\AddPlaceRequest;
use App\Http\Requests\UpdatePlaceRequest;
use App\Http\Resources\CursorPage;
use App\Http\Resources\PlaceResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;

// Les lieux sont communs à toutes les bandes : être connecté suffit.
final class PlaceController extends Controller
{
    private const PAGE_SIZE = 50;

    public function index(): JsonResponse
    {
        return CursorPage::respond(PlaceResource::class, Place::orderBy('id')->cursorPaginate(self::PAGE_SIZE));
    }

    public function store(AddPlaceRequest $request, AddPlace $add, #[CurrentUser] User $user): PlaceResource
    {
        return PlaceResource::make($add->handle($user, $request->place()));
    }

    public function update(UpdatePlaceRequest $request, string $place, UpdatePlace $update): PlaceResource
    {
        return PlaceResource::make($update->handle($place, $request->validated()));
    }
}
