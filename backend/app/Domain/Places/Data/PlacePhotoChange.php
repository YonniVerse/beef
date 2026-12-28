<?php

declare(strict_types=1);

namespace App\Domain\Places\Data;

final class PlacePhotoChange
{
    public function __construct(
        public readonly ?string $contents,
        public readonly ?string $format,
        public readonly bool $remove,
        public readonly ?string $credit,
    ) {}
}
