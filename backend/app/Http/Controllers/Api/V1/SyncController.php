<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Sync\Actions\PullChanges;
use App\Domain\Sync\Exceptions\InvalidSyncCursor;
use App\Http\Controllers\Controller;
use App\Http\Resources\SyncResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\Request;

final class SyncController extends Controller
{
    public function __invoke(Request $request, PullChanges $pull, #[CurrentUser] User $user): SyncResource
    {
        $cursor = $request->query('cursor');

        if (is_array($cursor)) {
            throw new InvalidSyncCursor;
        }

        return SyncResource::make($pull->handle($user, $cursor));
    }
}
