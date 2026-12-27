<?php

declare(strict_types=1);

namespace App\Domain\Notifications\Data;

use App\Domain\Notifications\Enums\NotificationType;

/** Ce qui vient d'arriver dans une bande. */
final readonly class CrewEvent
{
    /**
     * @param  string  $subjectId  repas, sortie, objectif ou nouveau membre, selon le type
     * @param  string|null  $actorId  personne à l'origine, jamais prévenue de sa propre action
     */
    public function __construct(
        public NotificationType $type,
        public string $crewId,
        public string $subjectId,
        public ?string $actorId = null,
    ) {}
}
