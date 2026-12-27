<?php

declare(strict_types=1);

return [
    // Jetons seulement : ni cookie, ni session, ni route CSRF.
    'guard' => [],
    'routes' => false,
    'stateful' => [],
    // Durée comptée depuis le dernier usage, dans AppServiceProvider.
    'expiration' => null,
];
