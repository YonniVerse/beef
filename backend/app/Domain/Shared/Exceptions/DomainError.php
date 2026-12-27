<?php

declare(strict_types=1);

namespace App\Domain\Shared\Exceptions;

use RuntimeException;

/** Refus métier : le code sert à la fois à l'application et de clé de traduction. */
abstract class DomainError extends RuntimeException
{
    public const CODE = '';

    public const STATUS = 409;

    public function __construct()
    {
        parent::__construct(static::CODE);
    }

    /** @return array<string, string> champs ajoutés à la réponse d'erreur */
    public function context(): array
    {
        return [];
    }
}
