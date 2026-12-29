<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Actions\HashGoogleId;
use App\Domain\Accounts\Models\User;
use App\Domain\Community\Actions\RecordContribution;
use App\Domain\Crews\Models\City;
use App\Domain\Crews\Models\CrewMember;
use App\Domain\Places\Exceptions\PlaceAlreadyExists;
use App\Domain\Places\Exceptions\PlaceNotFound;
use App\Domain\Places\Exceptions\PlaceOutOfCity;
use App\Domain\Places\Models\Place;
use Illuminate\Support\Facades\DB;

final class AddPlace
{
    private const DUPLICATE_RADIUS_KM = 0.05;

    private const NEW_ACCOUNT_DAYS = 30;

    private const NEW_ACCOUNT_LIMIT = 5;

    private const KNOWN_ACCOUNT_LIMIT = 20;

    public function __construct(
        private readonly FindNamedPlaceNearby $findNamedPlaceNearby,
        private readonly RecordContribution $recordContribution,
        private readonly HashGoogleId $hashGoogleId,
    ) {}

    /** @param array{id: string, name: string, address: ?string, type: string, aliases: list<string>, latitude: float, longitude: float} $input */
    public function handle(User $author, array $input): Place
    {
        // Un rejeu rend le lieu tel qu'il a été créé, sauf s'il est encore en attente pour une autre bande.
        $existing = Place::find($input['id']);
        if ($existing !== null) {
            return $this->replayedPlace($existing, $author);
        }

        return DB::transaction(function () use ($author, $input): Place {
            $existing = Place::find($input['id']);
            if ($existing !== null) {
                return $this->replayedPlace($existing, $author);
            }

            $lockedAuthor = User::whereKey($author->id)->lockForUpdate()->sole();
            $city = City::where('slug', City::DEFAULT_SLUG)->sole();

            if (! $city->covers($input['latitude'], $input['longitude'])) {
                throw new PlaceOutOfCity;
            }

            $this->refuseDuplicate($input['name'], $input['latitude'], $input['longitude']);

            $place = Place::createOrFirst(['id' => $input['id']], [
                ...$input,
                'city_id' => $city->id,
                'author_id' => $lockedAuthor->id,
                'author_key' => $this->hashGoogleId->handle((string) $lockedAuthor->google_id),
                'is_from_community' => true,
                'is_pending' => $this->mustWait($lockedAuthor),
            ]);

            if (! $place->wasRecentlyCreated) {
                return $this->replayedPlace($place, $lockedAuthor);
            }

            $this->recordContribution->recordCreation(
                $place, $lockedAuthor->id, $this->recordContribution->placeSnapshot($place),
            );

            return $place;
        });
    }

    private function replayedPlace(Place $place, User $author): Place
    {
        if (! $place->is_pending) {
            return $place;
        }

        $crewId = CrewMember::where('user_id', $author->id)->value('crew_id');
        $visible = Place::query()->accessibleToCrew(is_string($crewId) ? $crewId : null)->whereKey($place->id)->exists();

        return $visible ? $place : throw new PlaceNotFound;
    }

    private function mustWait(User $author): bool
    {
        if ($author->is_adding_blocked) {
            return true;
        }

        $isNew = $author->created_at !== null && $author->created_at->gt(now()->subDays(self::NEW_ACCOUNT_DAYS));
        $limit = $isNew ? self::NEW_ACCOUNT_LIMIT : self::KNOWN_ACCOUNT_LIMIT;
        $key = $this->hashGoogleId->handle((string) $author->google_id);
        $recent = Place::where('created_at', '>=', now()->subDay())
            ->where(fn ($query) => $query->where('author_key', $key)->orWhere('author_id', $author->id))->count();

        return $recent >= $limit;
    }

    private function refuseDuplicate(string $name, float $latitude, float $longitude): void
    {
        $duplicate = $this->findNamedPlaceNearby->handle($name, $latitude, $longitude, self::DUPLICATE_RADIUS_KM);

        if ($duplicate !== null) {
            throw new PlaceAlreadyExists($duplicate->id);
        }
    }
}
