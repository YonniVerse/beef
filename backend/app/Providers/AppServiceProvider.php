<?php

declare(strict_types=1);

namespace App\Providers;

use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Infrastructure\Google\JwtGoogleTokenVerifier;
use Illuminate\Cache\RateLimiting\Limit;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Support\ServiceProvider;

final class AppServiceProvider extends ServiceProvider
{
    public function register(): void
    {
        $this->app->bind(GoogleTokenVerifier::class, function (): GoogleTokenVerifier {
            $clientId = config('services.google.client_id');

            return new JwtGoogleTokenVerifier(is_string($clientId) ? $clientId : null);
        });
    }

    public function boot(): void
    {
        // Requêtes N+1 et attributs oubliés échouent en développement, jamais devant l'utilisateur.
        Model::shouldBeStrict(! $this->app->isProduction());
        $this->limitAttempts();
    }

    private function limitAttempts(): void
    {
        RateLimiter::for('sign-in', fn (Request $request): Limit => Limit::perMinute(10)->by((string) $request->ip()));

        RateLimiter::for('join-crew', fn (Request $request): array => [
            Limit::perMinute(5)->by('minute:'.$request->user()?->getAuthIdentifier()),
            Limit::perDay(30)->by('day:'.$request->user()?->getAuthIdentifier()),
        ]);
    }
}
