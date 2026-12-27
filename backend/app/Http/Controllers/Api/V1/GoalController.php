<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Goals\Actions\CreateGoal;
use App\Domain\Goals\Actions\MeasureGoals;
use App\Domain\Goals\Actions\RemoveGoal;
use App\Domain\Goals\Actions\UpdateGoal;
use App\Domain\Goals\Models\Goal;
use App\Http\Controllers\Controller;
use App\Http\Requests\CreateGoalRequest;
use App\Http\Requests\UpdateGoalRequest;
use App\Http\Resources\GoalResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Database\Eloquent\Collection;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Response;

// La lecture passe par la synchronisation. Un objectif est à toute la bande : chaque membre peut le changer.
final class GoalController extends Controller
{
    public function __construct(private readonly MeasureGoals $measureGoals) {}

    public function store(CreateGoalRequest $request, CreateGoal $create, #[CurrentUser] User $user): JsonResponse
    {
        $goal = $create->handle($user, $request->string('id')->lower()->toString(), $request->details());

        return $this->respond($user, $goal)->setStatusCode($goal->wasRecentlyCreated ? 201 : 200);
    }

    public function update(UpdateGoalRequest $request, string $goal, UpdateGoal $update, #[CurrentUser] User $user): JsonResponse
    {
        return $this->respond($user, $update->handle($user, $goal, $request->details()));
    }

    public function destroy(string $goal, RemoveGoal $remove, #[CurrentUser] User $user): Response
    {
        $remove->handle($user, $goal);

        return response()->noContent();
    }

    private function respond(User $user, Goal $goal): JsonResponse
    {
        return GoalResource::make($this->measureGoals->handle($user, new Collection([$goal]))[0])->response();
    }
}
