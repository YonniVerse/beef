# Beef server

Laravel 13 API with PostgreSQL, plus an admin page in React. The API contract is in [`openapi.yaml`](openapi.yaml).

Run every command from the root of the repository.

## Install

You need Docker and Git.

```sh
make setup
```

This creates the local configuration with a random password, builds the image, installs the dependencies, prepares the
database and enables the Git hooks. The server then answers at <http://localhost:18000/up>.

## Day to day

| Need | Command |
|---|---|
| Start, stop | `make up`, `make down` |
| Made-up group to try the app | `docker compose exec app php artisan beef:demo` |
| Tests | `docker compose exec app ./vendor/bin/pest` |
| Fix code style | `docker compose exec app ./vendor/bin/pint` |
| New migration | `docker compose exec app php artisan make:migration` |
| All checks | `make ci` |
| Some of the checks | `bin/ci backend`, `bin/ci android`, `bin/ci security` |

On a new clone, some tests fail until the admin pages are built. `bin/ci backend` builds them.

## Database

Backups use the `pg_dump` custom format and are encrypted with authenticated encryption before being written. The file is
created with 600 permissions, and an incomplete file is deleted if the backup fails.

```sh
read -r -s BACKUP_PASSPHRASE
export BACKUP_PASSPHRASE
```

Back up the project's local database:

```sh
bin/db-backup beef.dump.enc
```

To back up a remote database, read `SOURCE_DATABASE_URL` without leaving it in the shell history:

```sh
read -r -s SOURCE_DATABASE_URL
export SOURCE_DATABASE_URL
bin/db-backup neon.dump.enc
```

Restore a backup, into the project's local database only. The command asks for confirmation unless you pass `--yes`:

```sh
bin/db-restore beef.dump.enc
bin/db-restore --yes beef.dump.enc
```

A wrong password, or a truncated or altered file, is rejected without touching the database. Restoring replaces the `public`
schema and loads the backup in a single transaction.

## Production

The production image is the `production` target of `backend/Dockerfile`. It runs the migrations on startup and listens on the
port given by `PORT`. It expects `APP_KEY` (32 bytes in base64) and `DB_URL`.

`render.yaml` describes the free Render service: in Render, create a Blueprint from the repository, then enter the secrets it
asks for. Every push to `main` is deployed once the GitHub checks pass.
