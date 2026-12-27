<?php

declare(strict_types=1);

namespace App\Domain\Photos\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Actions\FindCurrentCrew;
use App\Domain\Photos\Models\Photo;
use Illuminate\Contracts\Pagination\CursorPaginator;
use Illuminate\Pagination\Cursor;

final class ListCrewPhotos
{
    private const PAGE_SIZE = 60;

    public function __construct(private readonly FindCurrentCrew $findCurrentCrew) {}

    /** @return CursorPaginator<int, Photo> */
    public function handle(User $user, ?Cursor $cursor): CursorPaginator
    {
        $crewId = $this->findCurrentCrew->handle($user)->id;

        return Photo::query()->join('meals', 'meals.id', '=', 'photos.meal_id')->where('meals.crew_id', $crewId)
            ->select(['photos.*', 'meals.place_id', 'meals.eaten_at'])->withCasts(['eaten_at' => 'datetime'])
            ->orderByDesc('meals.eaten_at')->orderByDesc('photos.id')
            ->cursorPaginate(self::PAGE_SIZE, cursor: $cursor);
    }
}
