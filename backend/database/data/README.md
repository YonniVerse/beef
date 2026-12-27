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

L'application ne les utilise plus côté serveur : le fichier reste parce que la migration 0008, non modifiable, le lit.

## Endroits où manger dehors

`diego-spots.json` contient 30 endroits publics tirés d'un relevé OpenStreetMap de 656 éléments, extrait par l'API Overpass
le 27 décembre 2026. Données © les contributeurs d'OpenStreetMap, sous licence ODbL.

- Gardés : places, parcs, jardins, monuments, centres culturels, stades, marchés et grands commerces, agences Telma.
- Écartés : tombes, plaques, panneaux d'information, écoles, santé, police, hôtels, administrations, lieux de culte, ports,
  terrains de sport, petits commerces et lieux déjà présents dans `diego-places.json`.
- Les éléments qui décrivent le même endroit sont réunis en un seul.
- `name` : nom courant. `aliases` : noms d'OpenStreetMap quand ils diffèrent, casse mise à part.
