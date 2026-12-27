<?php

declare(strict_types=1);

use Illuminate\Foundation\Application;
use Illuminate\Foundation\Configuration\Exceptions;
use Illuminate\Foundation\Configuration\Middleware;

return Application::configure(basePath: dirname(__DIR__))
    ->withRouting(
        api: __DIR__.'/../routes/api.php',
        apiPrefix: 'api/v1',
        health: '/up',
    )
    ->withMiddleware(function (Middleware $middleware): void {
        // Render termine le TLS devant le conteneur, dont l'adresse du proxy n'est pas fixe.
        $middleware->trustProxies(at: '*');
    })
    ->withExceptions(function (Exceptions $exceptions): void {
        // Le serveur ne parle qu'à l'application mobile : toutes les erreurs sont en JSON.
        $exceptions->shouldRenderJsonWhen(fn (): bool => true);
    })->create();
