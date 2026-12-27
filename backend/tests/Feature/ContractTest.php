<?php

declare(strict_types=1);

use Illuminate\Routing\Route;
use Illuminate\Support\Facades\Route as Router;
use Symfony\Component\Yaml\Yaml;

it('documents every API route and no other', function (): void {
    $routes = collect(Router::getRoutes()->getRoutes())
        ->filter(fn (Route $route): bool => str_starts_with($route->uri(), 'api/v1/'))
        ->map(fn (Route $route): string => strtolower($route->methods()[0]).' '.substr($route->uri(), 6));

    $documented = collect(Yaml::parseFile(base_path('openapi.yaml'))['paths'])
        ->flatMap(fn (array $operations, string $path): array => array_map(
            fn (string $method): string => "$method $path",
            array_keys($operations),
        ));

    expect($routes->sort()->values()->all())->toBe($documented->sort()->values()->all());
});
