# Beef

Beef est un carnet de repas pour les bandes de potes qui veulent goûter toute leur ville. La première est Diego Suarez, à
Madagascar. À chaque repas pris ensemble, un quartier de la carte se remplit, chacun note de son côté et les notes se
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

Copier la base locale :

```sh
docker compose exec -T postgres pg_dump -U beef -Fc beef > beef.dump
```

## Production

L'image de production est la cible `production` de `backend/Dockerfile`. Elle applique les migrations au démarrage et
écoute sur le port donné par `PORT`. Elle attend `APP_KEY`, `APP_URL` et `DB_URL`.
