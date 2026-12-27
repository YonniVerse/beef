# Lieux de départ de Diego Suarez

`diego-places.json` contient 82 lieux de Diego Suarez (Antsiranana, Madagascar) extraits d'OpenStreetMap via l'API
Overpass. L'extrait source compte 94 éléments : 9 sans nom,
2 doublons au même endroit et 1 lieu nommé seulement « restaurant » ont été écartés.

## Provenance
- Source : OpenStreetMap, extrait par l'API Overpass le 27 décembre 2026.
- Données © les contributeurs d'OpenStreetMap, disponibles sous licence ODbL (Open Database License).
- Aucune donnée extérieure n'a été ajoutée.

## Champs
- `osmId` : identifiant OpenStreetMap, `node/<id>` ou `way/<id>`.
- `name` : nom d'origine, espaces superflus retirés. Priorité à `name`, puis `name:fr`, puis `name:en`.
- `type` : `restaurant`, `fast_food`, `cafe` ou `bar` (tag `amenity`).
- `latitude`, `longitude` : position du noeud, ou centre du chemin (`center`).
- `cuisines` : valeurs du tag `cuisine` séparées par `;`, liste vide si inconnu.

## Règles de tri
Les lieux sont triés par identifiant numérique croissant, puis par type (`node` avant `way`) en cas d'égalité.
Deux lieux de même nom mais éloignés restent séparés.

## Quartiers
`diego-districts.json` contient les 23 quartiers de Diego Suarez : relations OpenStreetMap
`boundary=administrative`, `admin_level=10`, sous licence ODbL. `properties.id` est le numéro de la relation.

C'est la copie exacte de `android/app/src/main/assets/districts.geojson` : modifier les deux ensemble, `bin/ci backend`
échoue sinon. Une base déjà migrée ne relit pas ce fichier : un changement de contour demande une nouvelle migration.
