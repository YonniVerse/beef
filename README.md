# Beef

Beef est un carnet de repas pour les bandes de potes qui veulent goûter toute leur ville. La première est Diego Suarez, à
Madagascar. Le but est de goûter toute la carte de chaque restaurant, plat par plat. Chacun note de son côté et les notes se
découvrent en même temps.

Le projet démarre : le serveur est en place, l'application Android arrive.

## Organisation

| Dossier | Contenu |
|---|---|
| `backend/` | API Laravel 13 et PostgreSQL |
| `android/` | Application Kotlin et Jetpack Compose |

## Installer le serveur

Il faut Docker et Git.

```sh
make setup
```

La commande crée la configuration locale avec un mot de passe aléatoire, construit l'image, installe les dépendances,
prépare la base et active les hooks Git. Le serveur répond ensuite sur <http://localhost:18000/up>.

## Au quotidien

| Besoin | Commande |
|---|---|
| Démarrer, arrêter | `make up`, `make down` |
| Tests | `docker compose exec app ./vendor/bin/pest` |
| Corriger le style | `docker compose exec app ./vendor/bin/pint` |
| Nouvelle migration | `docker compose exec app php artisan make:migration` |
| Tous les contrôles | `make ci` |
| Une partie des contrôles | `bin/ci backend`, `bin/ci android`, `bin/ci security` |

## Base de données

Les sauvegardes utilisent le format custom de `pg_dump` et sont chiffrées avec un chiffrement authentifié avant d'être
écrites. Le fichier est créé avec les droits 600 et un fichier incomplet est supprimé en cas d'échec.

```sh
read -r -s BACKUP_PASSPHRASE
export BACKUP_PASSPHRASE
```

Sauvegarder la base locale du projet :

```sh
bin/db-backup beef.dump.enc
```

Pour sauvegarder une base distante, lire `SOURCE_DATABASE_URL` sans la laisser dans l'historique du shell :

```sh
read -r -s SOURCE_DATABASE_URL
export SOURCE_DATABASE_URL
bin/db-backup neon.dump.enc
```

Restaurer une sauvegarde dans la base locale du projet uniquement. La commande demande confirmation, sauf avec `--yes` :

```sh
bin/db-restore beef.dump.enc
bin/db-restore --yes beef.dump.enc
```

Un mauvais mot de passe, un fichier tronqué ou modifié est refusé sans modifier la base. La restauration remplace le
schéma `public` et restaure la sauvegarde en une seule transaction.

## Production

L'image de production est la cible `production` de `backend/Dockerfile`. Elle applique les migrations au démarrage et
écoute sur le port donné par `PORT`. Elle attend `APP_KEY` (32 octets en base64) et `DB_URL`.

`render.yaml` décrit le service gratuit de Render : dans Render, créer un Blueprint à partir du dépôt, puis saisir les secrets
demandés. Chaque envoi sur `main` est mis en ligne une fois les contrôles GitHub passés.
