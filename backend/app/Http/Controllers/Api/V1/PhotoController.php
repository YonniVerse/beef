<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Photos\Actions\AuthorizePhotoUpload;
use App\Domain\Photos\Actions\DeclarePhoto;
use App\Domain\Photos\Actions\DeletePhoto;
use App\Domain\Photos\Actions\ListCrewPhotos;
use App\Http\Controllers\Controller;
use App\Http\PageCursor;
use App\Http\Requests\DeclarePhotoRequest;
use App\Http\Resources\AlbumPhotoResource;
use App\Http\Resources\CursorPage;
use App\Http\Resources\PhotoResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Http\Response;

final class PhotoController extends Controller
{
    public function index(Request $request, ListCrewPhotos $list, #[CurrentUser] User $user): JsonResponse
    {
        $cursor = PageCursor::from($request, ['meals.eaten_at' => PageCursor::DATE, 'photos.id' => PageCursor::ID]);

        return CursorPage::respond(AlbumPhotoResource::class, $list->handle($user, $cursor));
    }

    public function sign(string $meal, AuthorizePhotoUpload $authorize, #[CurrentUser] User $user): JsonResponse
    {
        return response()->json(['data' => $authorize->handle($user, $meal)]);
    }

    public function store(DeclarePhotoRequest $request, string $meal, DeclarePhoto $declare): PhotoResource
    {
        /** @var User $user */
        $user = $request->user();

        return PhotoResource::make($declare->handle($user, $meal, $request->upload()));
    }

    public function destroy(string $photo, DeletePhoto $delete, #[CurrentUser] User $user): Response
    {
        $delete->handle($user, $photo);

        return response()->noContent();
    }
}
