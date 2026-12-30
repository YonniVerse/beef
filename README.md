<p align="center">
  <img src=".github/readme/banner.webp" alt="Beef, rate your restaurants with friends. Three screens of the app." width="100%">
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
  &nbsp;·&nbsp;
  <a href="CONTRIBUTING.md">Contribute</a>
</p>

We always go back to the same restaurants, and we always order the same thing. Beef keeps track of what your group has tasted
and what is left to try. After a meal, everyone rates their dishes on their own. You only see the others' ratings once you've
given yours, so nobody copies.

## How it started

Two friends and I promised each other we'd go out to eat at least once a month. This year, it finally became a habit.

One evening, a friend said: why don't we rate the dishes? We loved the idea. Then came the very niche dream: to
eat at every restaurant in Diego Suarez, our city in the north of Madagascar.

I thought we could make an app for that, just for us. That's Beef. We still have a lot of restaurants to go, and Diego is the
only city in the app for now.

## An evening with Beef

### Nobody knows where to go

Say how much you have between you. Beef suggests a place, the dishes and who shares what, based on what each of you likes. Still
can't decide? Let the random draw pick.

<img src=".github/readme/choose.webp" alt="A suggested restaurant with two pizzas for three people, who shares each one, and the total of 53,000 ariary." width="100%">

### Two of you split a pizza

Add the meal, tap the faces of the people sharing a dish, and it counts once. No network at the table? Beef sends everything
later.

<img src=".github/readme/share.webp" alt="Choosing dishes. The first pizza is shared by Mialy and Toky, and a second one can be shared by tapping a face." width="100%">

### Then everyone finds out

Each person rates in secret, and the faces go to their scores one by one. The person who disagrees most with you comes last.

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset=".github/readme/reveal-still.webp">
  <img src=".github/readme/reveal.webp" alt="Four friends sit around a pizza, then each face moves to its rating: one gives 5, two give 4, and Lova gives 2." width="100%">
</picture>

### There's always something left to taste

Every restaurant keeps its menu, with what your group has tried and what you'd probably like next.

<img src=".github/readme/explore.webp" alt="A restaurant page showing five dishes tasted out of eight, then dishes suggested because the person loves cheese or seafood." width="100%">

### And between two meals

The map shows the places around you, even offline. The calendar keeps your past meals and the next outing. A quick game asks what
you like, so the suggestions get better.

<img src=".github/readme/more.webp" alt="Three screens: the city map with a restaurant selected, a calendar with a photo on each day the group ate out, and the taste game asking about cheese." width="100%">

You can also keep your photos in an album, set goals together, and time how long a takeaway takes.

<sub>These are real screens with made-up restaurants and people. The app is in French for now, and
[translations are welcome](https://github.com/YonniVerse/beef/issues/50). Budget and tastes are still in beta.</sub>

## Get the app

Beef is free and runs on Android 8 or later.

1. Download [beef.apk](https://github.com/YonniVerse/beef/releases/latest/download/beef.apk) from your phone.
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

For the app, you need Android SDK 37 and JDK 21. With the server running and an emulator open:

```sh
adb reverse tcp:18000 tcp:18000
(cd android && ./gradlew installDebug)
docker compose exec app php artisan beef:demo
```

The last command creates a made-up group and prints the line that opens the app as one of its members, without a Google account.
To sign in for real, set your own Google client ID of type Web in `android/local.properties`, as `beef.googleClientId`.

Before sending a change:

```sh
make ci
```

`bin/ci backend`, `bin/ci android`, `bin/ci site` and `bin/ci security` each run a single part.

## Come and help

You don't need to know the whole project. Two good places to start:

- [Add an outing to the phone's calendar](https://github.com/YonniVerse/beef/issues/45)
- [Fix a label that gets cut off with large text](https://github.com/YonniVerse/beef/issues/52)

[`CONTRIBUTING.md`](CONTRIBUTING.md) covers the setup, the checks and the pull request. You can also
[browse the other issues](https://github.com/YonniVerse/beef/issues), report a bug or suggest an idea.

## Credits

- Places and map: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors, under the ODbL.
- Font: [Hanken Grotesk](site/src/fonts/OFL.txt), under the OFL.
- Dish photos: Wikimedia Commons. Authors and licenses are listed in [`photos.json`](site/src/data/photos.json). The white pizza in
  the images above is by David Berkowitz, under [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/).

## License

Beef is free software, under the [AGPL-3.0](LICENSE) license. You can use it, change it and share it. If you distribute your version
or offer it online, you must provide its code under the same license.

The name and logo are not included. [`NOTICE.md`](NOTICE.md) has the details and the exception for Google libraries.
