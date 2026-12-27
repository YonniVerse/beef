<?php

declare(strict_types=1);

use App\Domain\Crews\Models\Crew;
use App\Domain\Crews\Models\CrewMember;
use Illuminate\Database\Eloquent\Collection;

it('is ready from two members', function (int $count, bool $isReady): void {
    $members = new Collection(array_map(fn (): CrewMember => new CrewMember, range(1, $count)));

    expect((new Crew)->setRelation('members', $members)->isReady())->toBe($isReady);
})->with([[1, false], [2, true], [3, true]]);
