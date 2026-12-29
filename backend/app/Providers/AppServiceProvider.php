<?php

declare(strict_types=1);

namespace App\Providers;

use App\Domain\Accounts\Actions\HashGoogleId;
use App\Domain\Accounts\Contracts\GoogleTokenVerifier;
use App\Domain\Accounts\Models\User;
use App\Domain\Notifications\Contracts\PushSender;
use App\Domain\Photos\Contracts\PhotoStorage;
use App\Domain\Places\Contracts\PlacePhotoStorage;
use App\Infrastructure\Cloudinary\CloudinaryPhotoStorage;
use App\Infrastructure\Firebase\FirebasePushSender;
use App\Infrastructure\Firebase\ServiceAccount;
use App\Infrastructure\Google\JwtGoogleTokenVerifier;
use Illuminate\Cache\RateLimiting\Limit;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Support\ServiceProvider;
use Laravel\Sanctum\PersonalAccessToken;
use Laravel\Sanctum\Sanctum;

final class AppServiceProvider extends ServiceProvider
{
    private const IDLE_SESSION_DAYS = 90;

    public function register(): void
    {
        $this->app->bind(PhotoStorage::class, fn (): PhotoStorage => new CloudinaryPhotoStorage(
            (array) config('services.cloudinary'),
        ));
        $this->app->bind(PlacePhotoStorage::class, fn (): PlacePhotoStorage => new CloudinaryPhotoStorage(
            (array) config('services.cloudinary'),
        ));

        $this->app->bind(PushSender::class, function (): PushSender {
            $credentials = config('services.firebase.credentials');

            return new FirebasePushSender(ServiceAccount::decode(is_string($credentials) ? $credentials : null));
        });
        $this->app->bind(GoogleTokenVerifier::class, function (): GoogleTokenVerifier {
            $clientId = config('services.google.client_id');

            return new JwtGoogleTokenVerifier(is_string($clientId) ? $clientId : null);
        });
    }

    public function boot(): void
    {
        // Requêtes N+1 et attributs oubliés échouent en développement, jamais devant l'utilisateur.
        Model::shouldBeStrict(! $this->app->isProduction());
        $this->closeIdleSessions();
        $this->limitAttempts();
    }

    // Compté depuis le dernier usage : un téléphone hors ligne plusieurs semaines reste connecté.
    private function closeIdleSessions(): void
    {
        Sanctum::authenticateAccessTokensUsing(fn (PersonalAccessToken $token, bool $isValid): bool => $isValid
            && ($token->last_used_at ?? $token->created_at)?->gt(now()->subDays(self::IDLE_SESSION_DAYS)) === true);
    }

    private function limitAttempts(): void
    {
        RateLimiter::for('account', fn (Request $request): Limit => Limit::perMinute(120)
            ->by('account:'.$this->accountKey($request)));

        // Protège les offres gratuites de la base et des photos. Un envoi après une longue coupure s'étale sur
        // plusieurs minutes, en suivant `Retry-After`.
        RateLimiter::for('write', function (Request $request): array {
            $key = $this->accountKey($request).':'.$request->method().':'.$request->route()?->uri();

            return [Limit::perMinute(30)->by("minute:$key"), Limit::perDay(200)->by("day:$key")];
        });

        RateLimiter::for('sign-in', fn (Request $request): Limit => Limit::perMinute(10)->by((string) $request->ip()));
        RateLimiter::for('admin-login', fn (Request $request): Limit => Limit::perMinute(5)->by((string) $request->ip()));
        RateLimiter::for('admin', fn (Request $request): Limit => Limit::perMinute(60)->by((string) $request->ip()));

        RateLimiter::for('join-crew', fn (Request $request): array => [
            Limit::perMinute(5)->by('minute:'.$this->accountKey($request)),
            Limit::perDay(30)->by('day:'.$this->accountKey($request)),
        ]);
    }

    private function accountKey(Request $request): string
    {
        $user = $request->user();

        return $user instanceof User && is_string($user->google_id)
            ? app(HashGoogleId::class)->handle($user->google_id)
            : (string) $user?->getAuthIdentifier();
    }
}
