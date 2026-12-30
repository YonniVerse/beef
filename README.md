<p align="center">
  <img src=".github/readme/bandeau.webp" alt="Beef, rate your restaurants with friends. Three screens of the app." width="100%">
</p>

<p align="center">
  An Android app to taste every dish on your city's menus with your friends, one plate at a time.
</p>

<p align="center">
  <a href="https://github.com/YonniVerse/beef/releases/latest"><img src="https://img.shields.io/github/v/release/YonniVerse/beef?label=version&color=c93a1e" alt="Latest version"></a>
  <a href="https://github.com/YonniVerse/beef/actions/workflows/ci.yml"><img src="https://github.com/YonniVerse/beef/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI status"></a>
  <img src="https://img.shields.io/badge/Android-8%20or%20later-2c6a45?logo=android&logoColor=white" alt="Android 8 or later">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7a3b82?logo=kotlin&logoColor=white" alt="Kotlin and Jetpack Compose">
  <img src="https://img.shields.io/badge/Laravel-13-c93a1e?logo=laravel&logoColor=white" alt="Laravel 13">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL--3.0-23508e" alt="AGPL-3.0 license"></a>
</p>

<p align="center">
  <a href="https://github.com/YonniVerse/beef/releases/latest/download/beef.apk"><b>Download the APK</b></a>
  &nbsp;·&nbsp;
  <a href="https://beefapp.pages.dev/">Website</a>
  &nbsp;·&nbsp;
  <a href="https://beefapp.pages.dev/nouveautes/">What's new</a>
  &nbsp;·&nbsp;
  <a href="#run-the-project">Run the project</a>
</p>

## The idea

We always go back to the same restaurants, and we always order the same thing. Beef keeps track of what your group has already
tasted and what is left to try. After each meal, everyone rates their dishes on their own. You can't see the others' ratings
until you've given yours, so nobody copies.

The first city is Diego Suarez, in Madagascar. The app itself is in French for now, and
[translations are welcome](https://github.com/YonniVerse/beef/issues/50).

## What it looks like

<p align="center">
  <img src=".github/readme/1-notes.webp" alt="A meal rated by two friends who disagree about the pizza" width="32%">
  <img src=".github/readme/2-budget.webp" alt="A suggestion for 60,000 ariary: two pizzas for three people" width="32%">
  <img src=".github/readme/3-lieu.webp" alt="A restaurant's menu, with five dishes tasted out of eight" width="32%">
</p>
<p align="center">
  <img src=".github/readme/4-partage.webp" alt="Choosing dishes, with one pizza shared by two people" width="32%">
  <img src=".github/readme/5-jeu.webp" alt="The taste game, asking whether you like cheese" width="32%">
  <img src=".github/readme/6-tirage.webp" alt="The random draw, which has picked a restaurant" width="32%">
</p>

<p align="center"><sub>The restaurants, dishes and people in these images are made up.</sub></p>

## What you can do

| | |
|---|---|
| **Meals** | Pick who is at the table, what each person ate, and a photo. A shared dish only counts once. |
| **Ratings** | Rate each dish, then compare: you see right away who disagrees. |
| **Menus** | Follow the dishes you've tasted across the whole menu, with prices in ariary. |
| **Budget** (beta) | Enter an amount and get a place, dishes and a total. "Pas ce soir" (not tonight) moves on to the next one. |
| **Tastes** (beta) | Say what you love and what you don't eat. Suggestions take it into account. |
| **Random draw** | Let chance choose among your favorites, places nearby or your own selection. |
| **Takeaway** | Start a timer when you order to find out how long you wait. |
| **Memories** | Find your meal photos in an album, and set goals together. |

You can also record a meal offline. Beef sends it when the network comes back.

## Install

1. Download [beef.apk](https://github.com/YonniVerse/beef/releases/latest/download/beef.apk) from your phone. You need Android 8
   or later.
2. Open the file and allow your browser to install apps when Android asks.
3. Sign in with your Google account, then create a group or enter a friend's invitation code.

The app tells you when a new version is out. The [privacy page](https://beefapp.pages.dev/confidentialite/) (in French) explains
what Beef keeps and why.

## How it's built

| Part | Tools |
|---|---|
| App, [`android/`](android) | Kotlin, Jetpack Compose, Navigation 3, Room, WorkManager, MapLibre |
| Server, [`backend/`](backend) | PHP 8.5, Laravel 13, PostgreSQL, admin pages in React and TypeScript |
| Website, [`site/`](site) | Astro |
| Hosting | Render for the server, Neon for the database, Cloudinary for photos, Cloudflare Pages and GitHub Pages for the website |

A few choices that explain the code:

- The phone writes to its own database first, then a queue talks to the server. The app stays usable without a network.
- The server decides who sees what. A hidden rating is never sent to the other phones.
- Place and dish suggestions are computed on the phone, without any outside service. The code is in
  [`feature/taste/domain`](android/app/src/main/java/mg/beef/app/feature/taste/domain).
- The city map ships with the app and works offline.

## Run the project

For the server, you need Git and Docker:

```sh
make setup
```

This prepares the configuration, the image and the database. The server then answers at <http://localhost:18000/up>. Backups and
production are covered in [`backend/README.md`](backend/README.md).

For the app, you need Android SDK 37 and JDK 21. With the server running and a phone plugged in:

```sh
adb reverse tcp:18000 tcp:18000
cd android && ./gradlew installDebug
```

Signing in requires a Google client ID of type Web, set in `android/local.properties` as `beef.googleClientId`. Without it, the
app compiles but nobody can sign in. The [contributing guide](CONTRIBUTING.md#run-the-app-without-a-google-account) shows how to
open a local session instead.

Before sending a change:

```sh
make ci
```

`bin/ci backend`, `bin/ci android`, `bin/ci site` and `bin/ci security` each run a single part.

## Contribute

Found a bug or have an idea? Open an [issue](https://github.com/YonniVerse/beef/issues) with your phone model, the app version and
what happened. For code, [`CONTRIBUTING.md`](CONTRIBUTING.md) covers the setup, the checks and the pull request.

Issues and pull requests are in English. Older commits, code comments and the app's text are in French.

## Credits

- Places and map: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, under the ODbL.
- Font: [Hanken Grotesk](site/src/fonts/OFL.txt), under the OFL.
- Dish photos: Wikimedia Commons. Authors and licenses are listed in [`photos.json`](site/src/data/photos.json). The white pizza in
  the images above is by David Berkowitz, under [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/).

## License

Beef is free software, under the [AGPL-3.0](LICENSE) license. You can use it, change it and share it. If you distribute your version
or offer it online, you must provide its code under the same license.

The name and logo are not included. [`NOTICE.md`](NOTICE.md) has the details and the exception for Google libraries.
