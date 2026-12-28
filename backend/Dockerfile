# Versions exactes : une mise à jour de sécurité passe par une demande de fusion, pas par une reconstruction.
FROM dunglas/frankenphp:1.14.3-php8.5.14-alpine AS base
RUN install-php-extensions pdo_pgsql
COPY docker/php.ini /usr/local/etc/php/conf.d/zz-beef.ini
WORKDIR /app

FROM base AS dev
COPY --from=composer:2.11.4 /usr/bin/composer /usr/local/bin/composer
# Même identifiant que l'utilisateur de la machine : les fichiers créés dans le conteneur lui appartiennent.
ARG UID=1000
ARG GID=1000
RUN addgroup -g "${GID}" beef \
    && adduser -D -u "${UID}" -G beef beef \
    && chown -R beef:beef /data/caddy /config/caddy
ENV SERVER_NAME=:8000
USER beef

FROM node:26.13.1-alpine AS frontend
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY resources ./resources
COPY vite.config.ts tsconfig.json ./
RUN npm run build

FROM base AS vendor
COPY --from=composer:2.11.4 /usr/bin/composer /usr/local/bin/composer
COPY composer.json composer.lock ./
RUN composer install --no-dev --no-scripts --no-autoloader --prefer-dist --no-interaction --no-progress
COPY . .
COPY --from=frontend /app/public/build /app/public/build
RUN composer dump-autoload --optimize --classmap-authoritative --no-dev

FROM base AS production
COPY docker/php.production.ini /usr/local/etc/php/conf.d/zzz-production.ini
COPY --from=vendor --chown=www-data:www-data /app /app
COPY --chmod=0755 docker/entrypoint.sh /usr/local/bin/beef-entrypoint
# L'image donne à FrankenPHP le droit d'ouvrir les ports sous 1024. Render l'interdit, et le programme ne démarre plus.
RUN setcap -r /usr/local/bin/frankenphp \
    && chown -R www-data:www-data /data/caddy /config/caddy
USER www-data
ENTRYPOINT ["beef-entrypoint"]
CMD ["frankenphp", "run", "--config", "/etc/frankenphp/Caddyfile"]
