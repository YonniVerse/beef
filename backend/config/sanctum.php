<?php

declare(strict_types=1);

return [
    // Jetons seulement : ni cookie, ni session, ni route CSRF.
    'guard' => [],
    'routes' => false,
    'stateful' => [],
    // Le téléphone doit rester connecté après des semaines hors ligne.
    'expiration' => null,
];
