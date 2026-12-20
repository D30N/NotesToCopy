# Notes to Copy

**Your ready-to-copy notes & texts.**

A personal Quick Text Manager for Android. Save messages, paragraphs,
captions and replies you use often, organize them into categories, and copy
any of them to the clipboard with one tap — then paste into WhatsApp,
Telegram, Instagram or anywhere else.

- Package: `com.deon.notestocopy`
- Version: 1.1.3 (versionCode 5)
- Minimum Android: 8.0 (API 26) · Target: Android 14 (API 34)
- Notes work fully offline, no login, no account. All data stays on the
  device; the only network use is the optional in-app update check.

## Features

- **One-tap copy** — every note card in every layout has a copy button that
  copies the full text (line breaks, spaces and emojis preserved) and shows
  "Copied to clipboard!". A big Copy button is also on the note details screen.
- **Three layouts** — List, Grid (2 columns) and Grid (3 columns), switchable
  from the Home header and persisted across restarts.
- **Notes** — add, edit, delete (with confirmation), duplicate, favorite,
  pin (pinned notes always stay on top), unlimited multiline text.
- **Categories** — Replies, Personal, Work, Captions, Useful, Custom,
  Links, Wishes, Address and Payment are seeded once on first launch
  (upgrading from 1.0 renames the old long names in place and adds the
  four new ones; your notes and own categories are untouched).
  Create/rename/delete your own with a pastel color and optional emoji;
  note counts are shown, and empty categories are listed last. Deleting a
  category moves its notes to Uncategorized — notes are never deleted
  with a category.
- **Search** — instant local search across title, content and category name,
  with a clear button; works with every layout and category filter.
- **Favorites** — dedicated tab with direct copy.
- **Sorting** — custom order (long-press and drag notes to rearrange, in
  every layout; pinned notes stay on top and can only be dragged within
  their group), recently created, recently modified, title A–Z / Z–A
  (pinned always first), persisted. Dragging switches sorting to Custom
  order automatically.
- **Theme** — Light / Dark / System default, persisted. Indigo
  (#4B42D6) and lavender matching the app icon, on white cards.
- **Backup & restore** — export all notes and categories to a JSON file via
  the Storage Access Framework; import merges into existing data (new ids,
  categories matched by name, exact duplicates skipped, counts reported).
  Existing notes are never silently overwritten.
- **Sample notes** — optional demo notes, offered only while you have
  zero notes; never forced.
- **In-app update** — checks `https://deepakdeon.in/notestocopy/latest.json`
  at most once a day on launch (silent unless a newer version exists) and
  on demand from Settings → Check for updates. The APK is downloaded with
  progress, its SHA-256 is verified, and the system installer is launched
  (handling the "install unknown apps" permission). See
  [Publishing updates](#publishing-updates).
- Smooth animations throughout: screen/tab transitions, card
  enter/exit/placement, layout switching, drag lift, chip reordering.
- Unsaved-changes warning in the editor, share sheet from details/overflow,
  selectable text on the details screen, empty/no-results states.

## Screenshots

| Home (List) | Home (Grid) | Settings |
|---|---|---|
| ![Home, list view](screenshots/home-list.png) | ![Home, 2-column grid view](screenshots/home-grid.png) | ![Settings](screenshots/settings.png) |

## Download

- Latest release: https://github.com/D30N/NotesToCopy/releases/latest
- Direct APK: https://deepakdeon.in/notestocopy/NotesToCopy-1.1.3.apk

## Architecture

MVVM, single module, Kotlin + Jetpack Compose (Material Design 3).

```
app/src/main/java/com/deon/notestocopy/
├── MainActivity.kt          # entry point, theme from preferences
├── data/
│   ├── Models.kt            # Room entities (Note, Category), enums, defaults
│   ├── Daos.kt              # Room DAOs (Flow-based)
│   ├── AppDatabase.kt       # Room database singleton
│   ├── Preferences.kt       # DataStore Preferences (theme/layout/sort/seed flag)
│   ├── Repository.kt        # single data entry point, seeding, backup merge
│   ├── Logic.kt             # pure sorting/search/reorder/category logic
│   ├── Backup.kt            # JSON backup format + self-contained JSON codec
│   └── Update.kt            # in-app update check/download/verify/install
└── ui/
    ├── App.kt               # navigation shell, bottom bar, FAB
    ├── NotesViewModel.kt    # StateFlows + actions
    ├── HomeScreen.kt        # Home/Favorites, search, chips, 3 layouts
    ├── Components.kt        # note cards, copy/share helpers, dialogs
    ├── EditorScreen.kt      # add/edit with unsaved-changes guard
    ├── DetailsScreen.kt     # full note, Copy/Edit/Delete/Favorite/Pin/Share
    ├── CategoriesScreen.kt  # category management
    ├── SettingsScreen.kt    # theme/layout/sort/backup/about/version
    ├── Theme.kt             # Material 3 color schemes + typography
    └── Icons.kt             # hand-drawn vector icons (no icon-pack dependency)
```

- **Room** stores notes and categories (`notes-to-copy.db`, DB version 2);
  notes reference categories with `ON DELETE SET NULL`, so deleting a
  category uncategories its notes at the database level too. The 1 → 2
  migration adds the drag-reorder `sortOrder` column and backfills it
  (recently-modified first) — a real migration, never destructive, so
  upgrading from 1.0 keeps every note.
- **DataStore Preferences** stores theme, view style, sort order, the
  category-seeding flags (so deleted defaults never resurrect) and the
  last automatic update-check time.
- Sorting/search/filter and the backup JSON codec are pure Kotlin and
  covered by JVM unit tests in `app/src/test/`.

## Publishing updates

The app checks `https://deepakdeon.in/notestocopy/latest.json`. That
endpoint is **live** (published 12 Dec 2026 with the 1.1.0 files), so
in-app update checks work out of the box.

The published files mirror the contents of the `publish/` folder on the
website under `/notestocopy/`:

```
publish/latest.json            -> https://deepakdeon.in/notestocopy/latest.json
publish/NotesToCopy-1.1.3.apk  -> https://deepakdeon.in/notestocopy/NotesToCopy-1.1.3.apk
```

`latest.json` contains `versionName`, `versionCode`, `apkUrl`, `sha256`
(of the APK beside it) and `changelog`. For each future release, build the
APK, copy it into `publish/`, update `latest.json` (new versionCode,
apkUrl and the APK's SHA-256), and upload both files. Installed apps with
a lower versionCode will then offer the update.

## Build

Requirements: JDK 17, Android SDK platform 34 + build-tools 34.0.0.
Gradle 8.7, Android Gradle Plugin 8.5.2, Kotlin 1.9.24,
Compose BOM 2024.06.00, Room 2.6.1, DataStore 1.1.1.

### Android Studio

Open the project folder, let it sync, then **Run** on a device/emulator, or
**Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

### Command line

```bash
./gradlew assembleRelease        # release APK
./gradlew testReleaseUnitTest    # unit tests
```

Output: `app/build/outputs/apk/release/app-release.apk`

## Install

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

or copy the APK to the phone and open it (allow "install unknown apps" for
your file manager if Android asks).

## Signing note

The APK delivered with this project (1.1.3) is signed with a pinned **debug
keystore** kept on the build machine, so future builds install over it
without uninstalling. That is fine for personal use/sideloading, but it is
**not** Play Store release signing. For a store release, create your own
upload keystore and add a `release` signing config in `app/build.gradle.kts`
(the build only uses the pinned debug key when that keystore file exists on
the build machine; elsewhere it falls back to the default debug signing).

## Test results

Verified on the build machine (JDK 17, Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24):

- `./gradlew :app:assembleRelease` — **BUILD SUCCESSFUL**; release APK
  6,727,262 bytes, sha256
  `f36f2ef1d945e3922baeaa28eb8e8fe12da2d7727f74b11474b0da0e4bb708b2`,
  `com.deon.notestocopy`, versionName 1.1.0, versionCode 2, minSdk 26,
  targetSdk 34, label "Notes to Copy" (aapt2 badging).
- `./gradlew :app:testReleaseUnitTest` — **21 unit tests passed**
  (sorting incl. pinned-first and custom order, drag-reorder positions,
  search/filter, empty-categories-last, sample-notes-only-when-empty,
  category seeding/upgrade planning incl. no-resurrect and duplicate
  guards, backup JSON round-trip, update JSON parsing/version compare,
  migration SQL sanity).
- Room 1 → 2 migration additionally simulated against a 1.0-shaped SQLite
  database: all notes/categories preserved, `sortOrder` backfilled
  recently-modified-first.
- `./gradlew :app:lintRelease` — **passed**, 0 errors (warnings only).
- `apksigner verify` — signature valid; certificate identical to 1.0.0
  (pinned debug key, SHA-256 `17b3ff1f…67b77`), so 1.1.0 installs over
  1.0.0 keeping its data.
- Adaptive icon preview rendered and visually checked with circle and
  squircle masks: document + copy badge centered, nothing clipped.
- No Android device/emulator was attached to the build machine
  (`adb devices` empty), so on-device launch was **not** tested; install
  and smoke-test on a phone (drag reorder, update check) before wider
  distribution.

## License

MIT — see [LICENSE](LICENSE). © Deepak Deon

*This app was made by [Deon](https://deepakdeon.in)*
