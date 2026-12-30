# Contributing to Beef

Thanks for taking a look. You can help with code, translations, design, or a clear bug report.

## Pick something

- Browse the [open issues](https://github.com/YonniVerse/beef/issues). Those labeled
  [good first issue](https://github.com/YonniVerse/beef/labels/good%20first%20issue) are small and self-contained.
- Leave a comment before you start, so two people don't do the same work.
- For a new idea, or a change to a screen, open an issue first. We can agree on it before you write code.

## Set up

You need Git, Docker and a Bash shell. On Windows, use WSL. The app also needs Android SDK 37 and JDK 21. If you only work on
the server or the website, skip the Android part.

Fork the repository, clone your fork, then:

```sh
make setup
```

The first run takes a few minutes. The server then answers at <http://localhost:18000/up>.

### Run the app without a Google account

Signing in normally requires your own Google client ID. A debug build can open a session created on your local server instead.

1. Start an emulator running Android 8 or later. A debug build has the same application ID as the released app, so it can't be
   installed on a phone that already has Beef.
2. Install the app:

   ```sh
   adb reverse tcp:18000 tcp:18000
   cd android && ./gradlew installDebug && cd ..
   ```

3. Create a user on your local server. This prints an `adb` command:

   ```sh
   docker compose exec -e XDG_CONFIG_HOME=/tmp app php artisan tinker --execute='
   $user = App\Domain\Accounts\Models\User::firstOrCreate(["google_id" => "local-ana"], ["name" => "Ana", "email" => "ana@example.test"]);
   echo "adb shell \"am start --activity-clear-task -n mg.beef.app/.DebugStartActivity --es userId $user->id --es token \x27".$user->createToken("android")->plainTextToken."\x27\"\n";'
   ```

4. Run the printed command. Beef opens as Ana, who can create a group.

Photos need Cloudinary keys and push notifications need Firebase. Without them, the rest still works.

## Where things are

| Folder | What it contains |
|---|---|
| `android/app/src/main/java/mg/beef/app/feature/` | One folder per feature, usually split into `domain`, `data` and `ui` |
| `backend/app/Domain/` | Business rules, one folder per topic |
| `backend/openapi.yaml` | The contract between the app and the server |
| `site/src/` | The website |

A few words come back everywhere in the code:

| Word | Meaning |
|---|---|
| `crew` | The group of friends |
| `place` | A restaurant, a stall or a spot to eat |
| `meal` | A meal the group had |
| `outing` | A meal planned for later |
| `rating` | The score a person gives a dish |
| `reveal` | The moment everyone's ratings become visible |

## Write the change

- Start from `main` with a branch such as `feat/share-bill` or `fix/draw-large-text`.
- Add a test. For a bug, start with a test that reproduces it.
- Keep rules in the domain layer, not in a controller or a screen. The server decides who may see what.
- Reuse what is nearby before adding something new. Explain any new dependency in the pull request.
- Write names, new comments, commits and pull requests in English. Older comments are in French, and you can leave them.
- The app's text is in French and lives in `android/app/src/main/res/values/strings.xml`. If you don't speak French, write your
  best guess and say so. We'll fix it together.
- Add a new migration rather than editing an existing one.
- Never commit a secret, someone's location, or photos of real people.
- Leave version numbers and release notes alone. They are updated when a version is published.

## Check it

Run the part you changed:

| Part | Command |
|---|---|
| Server | `bin/ci backend` |
| App | `bin/ci android`, with `ANDROID_HOME` pointing to your SDK |
| Website | `bin/ci site` |
| Secrets and security rules | `bin/ci security` |

While you work, run only the tests you need:

```sh
docker compose exec app ./vendor/bin/pest tests/Feature/Outings
cd android && ./gradlew testDebugUnitTest --tests '*OutingPagesTest*'
```

On a new clone, some server tests fail until the admin pages are built. `bin/ci backend` builds them.

`make setup` installs a hook that runs every check before each push, which can take a while. If you already ran the part you
changed, `git push --no-verify` skips the hook. GitHub runs the checks on your pull request anyway.

## Open the pull request

Commits follow [Conventional Commits](https://www.conventionalcommits.org/), for example
`fix(app): keep the draw options readable with large text`.

Say what changes for the user, how you tested it, and what you couldn't test. For a screen, add a screenshot with made-up names,
in light and dark themes, and check it with the text size set to 200%.

A maintainer has to approve the checks on an outside contribution before they run, so they may not start right away.

## License

By contributing, you agree that your change is released under the [AGPL-3.0](LICENSE), with the exception described in
[`NOTICE.md`](NOTICE.md).

## Report a security problem

Please don't open a public issue. Use the [private report form](https://github.com/YonniVerse/beef/security/advisories/new).
