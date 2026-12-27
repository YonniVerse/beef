<?php

declare(strict_types=1);

use App\Domain\Shared\Exceptions\DomainError;
use Illuminate\Auth\AuthenticationException;
use Illuminate\Foundation\Application;
use Illuminate\Foundation\Configuration\Exceptions;
use Illuminate\Foundation\Configuration\Middleware;
use Illuminate\Http\Exceptions\ThrottleRequestsException;
use Illuminate\Http\JsonResponse;

$error = fn (string $code, int $status, array $headers = [], array $context = []): JsonResponse => response()
    ->json(['code' => $code, 'message' => __("errors.$code"), ...$context], $status, $headers);

return Application::configure(basePath: dirname(__DIR__))
    ->withRouting(
        api: __DIR__.'/../routes/api.php',
        apiPrefix: 'api/v1',
        health: '/up',
    )
    ->withMiddleware(function (Middleware $middleware): void {
        // Render termine le TLS devant le conteneur, dont l'adresse du proxy n'est pas fixe.
        $middleware->trustProxies(at: '*');
        // Pas de page de connexion : sans cela, un refus sans en-tête Accept finit en erreur 500.
        $middleware->redirectGuestsTo(fn (): ?string => null);
    })
    ->withExceptions(function (Exceptions $exceptions) use ($error): void {
        // Le serveur ne parle qu'à l'application mobile : toutes les erreurs sont en JSON.
        $exceptions->shouldRenderJsonWhen(fn (): bool => true);
        $exceptions->dontReport(DomainError::class);
        $exceptions->render(fn (DomainError $e): JsonResponse => $error($e::CODE, $e::STATUS, context: $e->context()));
        $exceptions->render(fn (AuthenticationException $e): JsonResponse => $error('unauthenticated', 401));
        $exceptions->render(fn (ThrottleRequestsException $e): JsonResponse => $error('too_many_attempts', 429, $e->getHeaders()));
    })->create();
