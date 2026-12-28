<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Menu\Actions\AddMenuItems;
use App\Domain\Menu\Actions\UpdateMenuItem;
use App\Domain\Menu\Models\MenuItem;
use App\Http\Controllers\Controller;
use App\Http\Requests\AddMenuItemsRequest;
use App\Http\Requests\UpdateMenuItemRequest;
use App\Http\Resources\MenuItemResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;

// La carte est commune à toutes les bandes : être connecté suffit.
final class MenuItemController extends Controller
{
    public function store(AddMenuItemsRequest $request, string $place, AddMenuItems $add, #[CurrentUser] User $user): JsonResponse
    {
        $items = $add->handle($user, $place, $request->items());
        $isNew = $items->contains(fn (MenuItem $item): bool => $item->wasRecentlyCreated);

        return MenuItemResource::collection($items)->response()->setStatusCode($isNew ? 201 : 200);
    }

    public function update(UpdateMenuItemRequest $request, string $menuItem, UpdateMenuItem $update, #[CurrentUser] User $user): MenuItemResource
    {
        return MenuItemResource::make($update->handle($menuItem, $request->changes(), $user));
    }
}
