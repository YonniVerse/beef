#!/bin/sh
# L'hébergeur gratuit n'offre ni shell ni commande de pré-déploiement : les migrations passent par le démarrage.
set -eu

export SERVER_NAME=":${PORT:-8000}"

# Pas de `artisan optimize` : il compile aussi des vues, que cette API n'a pas.
php artisan config:cache
php artisan event:cache
php artisan route:cache
php artisan migrate --force

exec "$@"
