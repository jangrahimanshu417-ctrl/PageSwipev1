# PageSwipe V1 - Android test app

Native Kotlin, Jetpack Compose and Material 3 book discovery for Android phones, tablets and foldables. Requires Android 8.0 or newer. No Android Studio, API key or app account is needed to try the GitHub-built APK.

**Build status:** this is source for a first test version, not a verified APK. Compilation, JVM tests and Android lint must succeed in GitHub Actions before installation. Device testing is still required. The Browser prototype is a design reference, not a native screenshot.

## Beginner guide: upload the source

Repository: https://github.com/jangrahimanshu417-ctrl/PageSwipev1

1. Download the new **PageSwipe-v1-GitHub-source.zip** package. Do not use the earlier `PageSwipe-source.zip`.
2. In Windows File Explorer, right-click the ZIP and select **Extract All**, then **Extract**.
3. Open the extracted folder. You should see `app`, `.github`, `.gitignore`, `build.gradle.kts`, `gradle.properties`, `settings.gradle.kts` and this `README.md`. These are the contents to upload.
4. Open your repository in your browser and sign in to GitHub.
5. If it is empty, click **uploading an existing file** in the Quick setup area. If files already exist, click **Add file > Upload files**.
6. Drag all the items from step 3 into the upload area, including the **app** and **.github** folders. Wait until the upload list finishes loading.
7. Upload the extracted contents, **not the ZIP and not an enclosing PageSwipe folder**. The repository root must contain `app/build.gradle.kts` and `.github/workflows/build-android-apk.yml`.
8. Under **Commit changes**, enter `Add PageSwipe V1 Android app`. Commit directly to **main**, then click **Commit changes**.
9. Return to the repository's **Code** tab. Check that `app` and `.github` are at the top level. Open `.github`, then `workflows`, and confirm `build-android-apk.yml` exists.

If a folder was missed, repeat **Add file > Upload files** for that folder. Do not choose GitHub's suggested Android workflow: the package already contains the correct one.

## Beginner guide: make and download the APK

1. Open the **Actions** tab in your repository.
2. If GitHub asks you to enable workflows, enable them for this repository.
3. Select **Build PageSwipe Android APK** on the left. A push to `main` starts it automatically.
4. If no run appears, click **Run workflow**, select **main**, then click the green **Run workflow** button.
5. Click the newest run. Yellow means queued/running. Allow around 5-15 minutes on the first build; dependency downloads can take longer.
6. Wait for a **green check mark**. If the run is red, open **test-and-build**, then the failed step. Share that run URL or the error text with Copilot; do not install an unverified or unrelated APK.
7. On the successful run's summary page, scroll down to **Artifacts**.
8. Click **PageSwipe-v1-Fold-native-apk**. GitHub downloads an artifact ZIP; you must be signed in.
9. Extract that downloaded ZIP. The installable file is **app-debug.apk**. The original source ZIP is not installable.

If the workflow is missing, check step 9 of the upload guide. If your branch is not `main`, choose it in **Run workflow** or change the repository's default branch to `main`; automatic pushes are configured for `main`.

## Beginner guide: install on Android

1. Transfer `app-debug.apk` to your phone using USB, your own OneDrive, or another transfer method you trust.
2. Open it using your phone's Files app.
3. If Android blocks the installation, open the offered settings and allow **Install unknown apps** for that specific Files/browser app. Return and tap **Install**.
4. Open **PageSwipe**. Choose your genres and theme, then tap **Build my first 100**. Keep internet available for catalog discovery.
5. Swipe left/right or use **Already Read**. After one reaction, you can open your Reading DNA and the studio.
6. After installing, disable the temporary unknown-apps permission if you no longer need it.

This APK is debug-signed for personal testing, not a Play Store release. GitHub debug keys may change across runs. If updating fails, **export a local JSON backup before uninstalling**, reinstall, then restore. Never upload signing keys, passwords or tokens.

## Included V1 features

- Nine genres: Fiction, Fantasy & Magic, Thrillers & Mystery, Sci-Fi, Historical & Romance, Leadership & Business, Self-Help, Psychology and Performance Mentalism.
- A first deck aiming for 100 unique curated/Open Library picks, balanced across selected genres before labelled related-genre expansion. If insufficient data exists, the actual smaller count and errors are shown. This is not a verified bestseller ranking.
- Left swipe / Not interested, centre **Already Read**, right swipe / Want to Read.
- Four read ratings: **Hooked!**, **Worth It!**, **Too Slow for Me!**, **Didn't Finish**.
- Optional unfinished reasons: Too slow, Not for me, Life got busy, or Skip. Being busy and unspecified unfinished status do not penalize taste.
- Weak swipe signals and stronger read-rating signals update Reading DNA. Genre traits are transparent editorial heuristics, not psychological measurements. Strong positive ratings can introduce learned genres to recommendations.
- For You has temporary genre/pace filters and pull-down refresh plus a refresh button. Unknown pacing remains included and explicitly labelled. Fresh remote batches use saved pagination and exclude books already in the profile by work identity, ISBN or normalized title/author.
- Three-prompt Matchmaker: pace, reading rhythm and genre. One random unswiped pick with a short reason. Only known matching pace is eligible; short daily chapters require an explicit editorial/user tag. Exhaustion is explained.
- **Bookshelf** with Want to Read, Reading, Finished and Unfinished sections, search, spine/list views, progress and editable notes.
- Open Library search and manual add/rating, CSV import, and public Google Play Books links. Play Books links do not import purchased/private libraries. No Google Books API key is needed.
- Five themes: Vintage Study, Clean & Modern, Botanical Conservatory, Midnight Lounge and **AMOLED Night Sky**.
- AMOLED uses a continuous pure-black background with subtle static stars only: no moon, grey or parchment panels. Black reading surfaces and ice-blue accents keep controls readable. A personal photo takes precedence over the sky.
- Fold-aware layouts use available width and actual separating/occluding hinge bounds. Portrait scrolls the full dossier; larger windows use companion panes.
- Foreground-only native PCM lofi; no streaming service. Mixer settings are backed up.
- Local autosave and explicit JSON backup/restore.

## Local backup / restore

Tap the top-right palette icon, then **Save local JSON backup**. Android asks where to save it; choose a device folder for a strictly local backup.

JSON includes books, reaction states, ratings, unfinished reasons, progress, notes, genres, themes, DNA baseline, Matchmaker choices, discovery filters, active/initial decks, catalog pagination, navigation and mixer settings. Live DNA is recalculated on restore.

**Restore local JSON** validates the complete document and asks before replacing the profile. Invalid, oversized, duplicate-ID and unsupported-format files are rejected. A corrupt autosave is not silently overwritten.

Native format: `PageSwipeNativeProfile`, **version 2**. Version 1 native profiles migrate on import; old serialized genre/rating enum names remain supported. Browser design backups (`PageSwipeDesignPreview`) are separate and cannot restore the native app.

Custom photo URIs are recorded, but image bytes/permissions are not portable: re-select the photo on another device. Android automatic/cloud app backup is disabled.

CSV requires `title,author`. Optional fields: `style` (enum or displayed genre), `pacing` (`BREAKNECK`, `STEADY`, `RELAXED`), `pages`, `isbn`. Quotes and embedded commas are supported. Missing style defaults to Fantasy & Magic; review imported tags. Existing books are not overwritten on CSV import.

## Honest metadata and test limitations

- Curated summaries and pacing/chapter tags are editorial; live catalog pacing stays unknown. Page counts vary by edition. Recommendation percentages are heuristic scores, not probabilities.
- Catalog pagination is not an endless guarantee: providers can fail, exhaust results or change ordering. Errors are visible; no saved/read/passed title is silently recycled.
- Review summaries/scores and verified review URLs are not integrated. Review-search links show a spoiler warning. No endorsement or quotation is fabricated.
- Notes contain only text you supply. This is not an ebook reader and does not contain full copyrighted books or verified late-act spoiler notes.
- Accent randomization and embedded custom-photo backups are not included.
- Actual native visual parity, hinge behavior, Android file permissions and audio require device testing.

## First-device test checklist

1. Try all five themes, including stars-only AMOLED, and each For You card action.
2. Rate with all four options; verify Life got busy/Skip do not penalize DNA, and Too slow affects pacing.
3. Change temporary filters; verify onboarding genres are unchanged and unknown pace is labelled.
4. Refresh repeatedly; check new work IDs/titles, no reacted repeats, offline errors and exhaustion.
5. Run all three Matchmaker prompts; check known pace, chapter-tag restrictions and consumed-pick exclusion.
6. Add a book from Open Library and manually; rate it and try the public Play Books link.
7. Move through Bookshelf sections, update progress and edit three notes.
8. Back up, change books/theme/filters, restore and compare. Reject malformed and browser-preview JSON without losing current data.
9. Fold/unfold each tab, rotate and try split-screen; check the actual hinge does not obscure controls.
10. Play/mute audio, change levels, background the app and confirm playback stops.

## Build configuration

GitHub Actions installs Java 17, Android API 35 and Gradle 8.9, then runs:

```text
gradle --no-daemon --stacktrace testDebugUnitTest lintDebug assembleDebug
```

AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01; minSdk 26, compile/targetSdk 35. This project uses a pinned Gradle installation, not a Gradle wrapper. For local builds, install those tools and set `ANDROID_HOME`.

Focused JVM tests cover swipe/DNF learning, filtering, fresh-work deduplication, 100-book selection, Matchmaker, native backup migration and CSV. A green Actions run confirms compilation/tests/lint, not device behavior.
