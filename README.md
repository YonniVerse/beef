<p align="center">
  <img src=".github/readme/bandeau.webp" alt="Beef, note tes restos entre amis. Trois écrans de l'application." width="100%">
</p>

<p align="center">
  Une appli Android pour goûter toute la carte des restos de ta ville avec tes amis, plat par plat.
</p>

<p align="center">
  <a href="https://github.com/YonniVerse/beef/releases/latest"><img src="https://img.shields.io/github/v/release/YonniVerse/beef?label=version&color=c93a1e" alt="Dernière version"></a>
  <a href="https://github.com/YonniVerse/beef/actions/workflows/ci.yml"><img src="https://github.com/YonniVerse/beef/actions/workflows/ci.yml/badge.svg?branch=main" alt="Contrôles"></a>
  <img src="https://img.shields.io/badge/Android-8%20ou%20plus-2c6a45?logo=android&logoColor=white" alt="Android 8 ou plus récent">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7a3b82?logo=kotlin&logoColor=white" alt="Kotlin et Jetpack Compose">
  <img src="https://img.shields.io/badge/Laravel-13-c93a1e?logo=laravel&logoColor=white" alt="Laravel 13">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licence-AGPL--3.0-23508e" alt="Licence AGPL-3.0"></a>
</p>

<p align="center">
  <a href="https://github.com/YonniVerse/beef/releases/latest/download/beef.apk"><b>Télécharger l'APK</b></a>
  &nbsp;·&nbsp;
  <a href="https://yonniverse.github.io/beef/">Site</a>
  &nbsp;·&nbsp;
  <a href="https://yonniverse.github.io/beef/nouveautes/">Nouveautés</a>
  &nbsp;·&nbsp;
  <a href="#lancer-le-projet">Lancer le projet</a>
</p>

## L'idée

On retourne toujours dans les mêmes restos, et on y prend toujours la même chose. Beef garde la liste de ce que ton groupe a
déjà goûté et de ce qu'il reste à essayer. Après chaque repas, chacun note ses plats dans son coin. Tu ne vois pas les notes
des autres avant d'avoir donné la tienne, donc personne ne copie.

La première ville est Diego Suarez, à Madagascar.

## À quoi ça ressemble

<p align="center">
  <img src=".github/readme/1-notes.webp" alt="Un repas noté par deux amis qui ne sont pas d'accord sur la pizza" width="32%">
  <img src=".github/readme/2-budget.webp" alt="Une proposition pour 60 000 ariary : deux pizzas pour trois" width="32%">
  <img src=".github/readme/3-lieu.webp" alt="La carte d'un resto, avec cinq plats goûtés sur huit" width="32%">
</p>
<p align="center">
  <img src=".github/readme/4-partage.webp" alt="Le choix des plats, avec une pizza partagée à deux" width="32%">
  <img src=".github/readme/5-jeu.webp" alt="Le jeu des goûts, qui demande si tu aimes le fromage" width="32%">
  <img src=".github/readme/6-tirage.webp" alt="Le tirage au hasard, qui a choisi un resto" width="32%">
</p>

<p align="center"><sub>Les restos, les plats et les personnes de ces images sont inventés.</sub></p>

## Ce qu'on peut faire

| | |
|---|---|
| **Repas** | Choisir qui est à table, les plats de chacun et une photo. Un plat partagé ne compte qu'une fois. |
| **Notes** | Noter chaque plat, puis comparer les avis : on voit tout de suite qui n'est pas d'accord. |
| **Cartes des restos** | Suivre les plats goûtés sur toute la carte, avec les prix en ariary. |
| **Budget** (bêta) | Donner une somme et recevoir un lieu, des plats et un total. « Pas ce soir » passe au suivant. |
| **Goûts** (bêta) | Dire ce qu'on adore et ce qu'on ne mange pas. Les propositions en tiennent compte. |
| **Tirage** | Laisser le hasard choisir parmi les favoris, les lieux autour de soi ou une sélection. |
| **À emporter** | Lancer un chrono à la commande pour savoir combien de temps on attend. |
| **Souvenirs** | Retrouver les photos des repas dans un album, et se fixer des objectifs à plusieurs. |

Un repas s'enregistre aussi sans connexion. Beef l'envoie quand le réseau revient.

## Installer

1. Télécharge [beef.apk](https://github.com/YonniVerse/beef/releases/latest/download/beef.apk) depuis ton téléphone. Il faut
   Android 8 ou plus récent.
2. Ouvre le fichier et autorise ton navigateur à installer des applications quand Android le demande.
3. Connecte-toi avec ton compte Google, puis crée un groupe ou entre le code d'invitation d'un ami.

L'app prévient quand une nouvelle version sort. La [page de confidentialité](https://yonniverse.github.io/beef/confidentialite/)
dit ce que Beef garde et pourquoi.

## Comment c'est fait

| Partie | Outils |
|---|---|
| Application, [`android/`](android) | Kotlin, Jetpack Compose, Navigation 3, Room, WorkManager, MapLibre |
| Serveur, [`backend/`](backend) | PHP 8.5, Laravel 13, PostgreSQL, administration en React et TypeScript |
| Site, [`site/`](site) | Astro |
| Mise en ligne | Render pour le serveur, Neon pour la base, Cloudinary pour les photos, GitHub Pages pour le site |

Quelques choix qui expliquent le code :

- Le téléphone écrit d'abord dans sa propre base, puis une file d'envoi parle au serveur. L'app reste donc utilisable sans
  réseau.
- Le serveur décide de qui voit quoi. Une note cachée n'est jamais envoyée aux autres téléphones.
- Les propositions de lieux et de plats se calculent sur le téléphone, sans service extérieur. Le code est dans
  [`feature/taste/domain`](android/app/src/main/java/mg/beef/app/feature/taste/domain).
- Le plan de la ville est fourni avec l'app et s'affiche hors connexion.

## Lancer le projet

Pour le serveur, il faut Git et Docker :

```sh
make setup
```

La commande prépare la configuration, l'image et la base. Le serveur répond ensuite sur <http://localhost:18000/up>. Les
sauvegardes et la mise en production sont expliquées dans [`backend/README.md`](backend/README.md).

Pour l'application, il faut le SDK Android 37 et un JDK 21. Avec le serveur lancé et un téléphone branché :

```sh
adb reverse tcp:18000 tcp:18000
cd android && ./gradlew installDebug
```

La connexion demande un identifiant client Google de type Web, à mettre dans `android/local.properties` sous le nom
`beef.googleClientId`. Sans lui, l'app se compile mais personne ne peut se connecter.

Avant d'envoyer une modification :

```sh
make ci
```

`bin/ci backend`, `bin/ci android`, `bin/ci site` et `bin/ci security` lancent une seule partie.

## Participer

Un bug ou une idée : ouvre une [issue](https://github.com/YonniVerse/beef/issues) avec le modèle de ton téléphone, la version
de l'app et ce qui s'est passé. Pour du code, pars d'une branche, ajoute un test et propose une demande de fusion vers `main`.

## Crédits

- Lieux et plan : © les contributeurs d'[OpenStreetMap](https://www.openstreetmap.org/copyright), sous licence ODbL.
- Police : [Hanken Grotesk](site/src/fonts/OFL.txt), sous licence OFL.
- Photos de plats : Wikimedia Commons. Les auteurs et les licences sont dans [`photos.json`](site/src/data/photos.json). La pizza
  blanche des images ci-dessus est de David Berkowitz, sous licence [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/).

## Licence

Beef est un logiciel libre, sous licence [AGPL-3.0](LICENSE). Tu peux l'utiliser, le modifier et le partager. Si tu distribues ta
version ou si tu la proposes en ligne, tu dois donner son code sous la même licence.

Le nom et le logo ne sont pas compris. [`NOTICE.md`](NOTICE.md) donne les détails et l'exception pour les bibliothèques Google.
