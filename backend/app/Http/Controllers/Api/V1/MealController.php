<?php

declare(strict_types=1);

namespace App\Http\Controllers\Api\V1;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Meals\Actions\CorrectMeal;
use App\Domain\Meals\Actions\DeleteMeal;
use App\Domain\Meals\Actions\FindCrewMeal;
use App\Domain\Meals\Actions\RecordMeal;
use App\Domain\Meals\Models\Meal;
use App\Domain\Ratings\Actions\RateMeal;
use App\Http\Controllers\Controller;
use App\Http\PageCursor;
use App\Http\Requests\CorrectMealRequest;
use App\Http\Requests\RateMealRequest;
use App\Http\Requests\RecordMealRequest;
use App\Http\Resources\CursorPage;
use App\Http\Resources\MealResource;
use Illuminate\Container\Attributes\CurrentUser;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Http\Response;

// Chaque action part de la bande du compte : l'appartenance fait office de droit.
final class MealController extends Controller
{
    private const PAGE_SIZE = 20;

    public function index(Request $request, FindCurrentCrew $findCrew, #[CurrentUser] User $user): JsonResponse
    {
        $cursor = PageCursor::from($request, ['eaten_at' => PageCursor::DATE, 'id' => PageCursor::ID]);
        $page = Meal::where('crew_id', $findCrew->handle($user)->id)->with(MealResource::RELATIONS)
            ->orderByDesc('eaten_at')->orderByDesc('id')->cursorPaginate(self::PAGE_SIZE, cursor: $cursor);

        return CursorPage::respond(MealResource::class, $page);
    }

    public function store(RecordMealRequest $request, RecordMeal $record, #[CurrentUser] User $user): MealResource
    {
        return MealResource::make($record->handle($user, $request->meal()));
    }

    public function show(string $meal, FindCrewMeal $find, FindCurrentCrew $findCrew, #[CurrentUser] User $user): MealResource
    {
        return MealResource::make($find->handle($findCrew->handle($user)->id, $meal));
    }

    public function update(CorrectMealRequest $request, string $meal, CorrectMeal $correct, #[CurrentUser] User $user): MealResource
    {
        return MealResource::make($correct->handle($user, $meal, $request->extras(), $request->eatenAt()));
    }

    public function destroy(string $meal, DeleteMeal $delete, #[CurrentUser] User $user): Response
    {
        $delete->handle($user, $meal);

        return response()->noContent();
    }

    public function rate(RateMealRequest $request, string $meal, RateMeal $rate): MealResource
    {
        /** @var User $user */
        $user = $request->user();
        /** @var array<string, int|string|null> $input */
        $input = $request->safe()->except('tastes');
        /** @var list<array{menuItemId: string, score: int}> $tastes */
        $tastes = $request->validated('tastes');
        $scores = array_column($tastes, 'score', 'menuItemId');

        // Toujours 200 : le repas existait déjà, même quand la note est nouvelle.
        return MealResource::make($rate->handle($user, $meal, $input, array_change_key_case($scores)));
    }
}
