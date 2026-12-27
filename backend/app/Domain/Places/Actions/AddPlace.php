<?php

declare(strict_types=1);

namespace App\Domain\Places\Actions;

use App\Domain\Accounts\Models\User;
use App\Domain\Crews\Models\City;
use App\Domain\Places\Models\Place;

final class AddPlace
{
    public function __construct(private readonly LocateDistrict $locateDistrict) {}

    /** @param array{id: string, name: string, type: string, latitude: float, longitude: float} $input */
    public function handle(User $author, array $input): Place
    {
        $cityId = City::where('slug', City::DEFAULT_SLUG)->sole()->id;
        $district = $this->locateDistrict->handle($cityId, $input['latitude'], $input['longitude']);

        return Place::createOrFirst(['id' => $input['id']], [
            ...$input,
            'city_id' => $cityId,
            'district_id' => $district?->id,
            'author_id' => $author->id,
        ]);
    }
}
