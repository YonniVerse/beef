<?php

declare(strict_types=1);

namespace App\Domain\Places\Exceptions;

use App\Domain\Shared\Exceptions\DomainError;

final class PlaceAlreadyExists extends DomainError
{
    public const CODE = 'place_already_exists';

    public function __construct(public readonly string $placeId)
    {
        parent::__construct();
    }

    public function context(): array
    {
        return ['placeId' => $this->placeId];
    }
}
