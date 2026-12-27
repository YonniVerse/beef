#!/bin/sh
# L'hébergeur gratuit n'offre ni shell ni commande de pré-déploiement : les migrations passent par le démarrage.
set -eu

export SERVER_NAME=":${PORT:-8000}"
export APP_URL="${APP_URL:-${RENDER_EXTERNAL_URL:-http://localhost}}"

# Render génère une clé en base64 sans le préfixe que Laravel attend.
case "${APP_KEY:?APP_KEY est obligatoire}" in
    base64:*) ;;
    *) export APP_KEY="base64:$APP_KEY" ;;
esac

# Pas de `artisan optimize` : il compile aussi des vues, que cette API n'a pas.
php artisan config:cache
php artisan event:cache
php artisan route:cache
php artisan migrate --force

exec "$@"
