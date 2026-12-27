<?php

declare(strict_types=1);

namespace App\Providers;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Support\ServiceProvider;

final class AppServiceProvider extends ServiceProvider
{
    public function boot(): void
    {
        // Requêtes N+1 et attributs oubliés échouent en développement, jamais devant l'utilisateur.
        Model::shouldBeStrict(! $this->app->isProduction());
    }
}
