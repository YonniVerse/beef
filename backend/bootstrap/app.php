<?php

declare(strict_types=1);

use App\Domain\Shared\Exceptions\DomainError;
use App\Http\Middleware\RejectLargeApiRequests;
use App\Http\Middleware\ThrottleAdminVisits;
use Illuminate\Auth\AuthenticationException;
use Illuminate\Foundation\Application;
use Illuminate\Foundation\Configuration\Exceptions;
use Illuminate\Foundation\Configuration\Middleware;
use Illuminate\Http\Exceptions\ThrottleRequestsException;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Session\Middleware\StartSession;
use Illuminate\Validation\ValidationException;
use Symfony\Component\HttpFoundation\Response as SymfonyResponse;
use Symfony\Component\HttpKernel\Exception\HttpExceptionInterface;

$error = fn (string $code, int $status, array $headers = [], array $context = []): JsonResponse => response()
    ->json(['code' => $code, 'message' => __("errors.$code"), ...$context], $status, $headers);

return Application::configure(basePath: dirname(__DIR__))
    ->withRouting(
        api: __DIR__.'/../routes/api.php',
        apiPrefix: 'api/v1',
        web: __DIR__.'/../routes/web.php',
        health: '/up',
    )
    ->withMiddleware(function (Middleware $middleware): void {
        // Render termine le TLS devant le conteneur, dont l'adresse du proxy n'est pas fixe.
        $middleware->trustProxies(at: '*');
        // Pas de page de connexion : sans cela, un refus sans en-tête Accept finit en erreur 500.
        $middleware->redirectGuestsTo(fn (): ?string => null);
        $middleware->append(RejectLargeApiRequests::class);
        $middleware->prependToPriorityList(before: StartSession::class, prepend: ThrottleAdminVisits::class);
    })
    ->withExceptions(function (Exceptions $exceptions) use ($error): void {
        // Le serveur ne parle qu'à l'application mobile : toutes les erreurs sont en JSON.
        $exceptions->shouldRenderJsonWhen(fn (Request $request): bool => $request->is('api/*') || $request->expectsJson());
        $exceptions->dontReport(DomainError::class);
        $exceptions->render(function (DomainError $exception, Request $request) use ($error): JsonResponse|SymfonyResponse {
            if ($request->is('admin', 'admin/*')) {
                return back()->with('error', __('errors.'.constant($exception::class.'::CODE')));
            }

            return $error($exception::CODE, $exception::STATUS, context: $exception->context());
        });
        $exceptions->render(fn (AuthenticationException $e): JsonResponse => $error('unauthenticated', 401));
        $exceptions->render(fn (ThrottleRequestsException $e): JsonResponse => $error('too_many_attempts', 429, $e->getHeaders()));
        $exceptions->render(function (Throwable $exception, Request $request): ?SymfonyResponse {
            if (! $request->is('admin', 'admin/*')) {
                return null;
            }

            $back = static fn () => $request->routeIs('admin.login.store')
                ? to_route('admin.login')
                : back();

            if ($exception instanceof ValidationException) {
                return $back()->withErrors($exception->errors());
            }

            if ($exception instanceof HttpExceptionInterface
                && $exception->getStatusCode() >= 400
                && $exception->getStatusCode() < 500
                && $exception->getStatusCode() !== 419) {
                return $back()->with('error', $exception->getMessage());
            }

            return null;
        });
    })->create();
