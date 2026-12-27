#!/bin/sh
# L'hébergeur gratuit n'offre ni shell ni commande de pré-déploiement : les migrations passent par le démarrage.
set -eu

export SERVER_NAME=":${PORT:-8000}"

php artisan optimize
php artisan migrate --force

exec "$@"
