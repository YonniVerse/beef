<?php

declare(strict_types=1);

namespace App\Domain\Menu\Data;

use App\Domain\Menu\Models\MenuItem;

/** Ce qu'un import change à une carte, avant ou après l'écriture. */
final readonly class MenuChanges
{
    /**
     * @param  list<MenuItem>  $added
     * @param  list<DishChange>  $changed
     * @param  list<MenuItem>  $retired
     */
    public function __construct(public array $added, public array $changed, public array $retired) {}
}
