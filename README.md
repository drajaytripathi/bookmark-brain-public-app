# Bookmark Brain

One tidy, searchable library for your messy pile of bookmarks, on Android (Windows version planned).

## What it does

Most people have hundreds of bookmarks scattered across browsers and folders. Bookmark Brain brings them into one library on your phone where you can search, filter, add notes and sort them into your own categories. Everything works by hand with no account. If you want help, you can add your own free Google Gemini key and let AI suggest categories and sort the links for you, while you stay in control.

**Status:** early Android test version (1.000). The Windows program and phone-to-PC sync are not built yet.

## Key features

- Search, filter, add, edit and hide bookmarks, with notes on each one.
- Your own categories: add, rename, delete and sort by hand. No key needed.
- **Optional AI sorting** with your own free [Google Gemini key](https://aistudio.google.com/app/apikey): the AI proposes categories from your bookmarks, you edit and approve them, then it sorts and adds tags and short summaries.
- Import a standard bookmarks HTML file from any browser, and export your library back to one, so you are never locked in.
- Save a link from any app with Android's "Share" button.

### Tell the AI what to do, link by link

Write an instruction in a bookmark's note and the AI follows it for that link when sorting.

- Put it in quotes, starting with `@AI`: `for my trip "@AI move to Travel and add tag goa"`
- Or start the whole note with `@AI`, without quotes: `@AI put this under Recipes`

| Note on a bookmark | What the AI receives |
|---|---|
| `useful for thesis "@AI add tag thesis"` | Only `add tag thesis` |
| `@AI put this under Recipes` | The whole note |
| `ask Ravi about @AI tools` | Nothing (not quoted and not at the start) |

The AI can change that link's category, tags, summary or title, or hide it. Once done, the instruction disappears and your own words stay.

## Download and install

Get the APK from the [latest release](https://github.com/drajaytripathi/bookmark-brain-public-app/releases/latest) (currently 1.000, a test build). It needs Android 8.0 (API 26) or newer. Allow "install from unknown sources" to install an APK from outside the Play Store.

## Tech stack

- Kotlin Android shell around a WebView; no third-party libraries.
- The screen and AI logic are one HTML file (`shared/app.html`), designed to be shared with a future Windows program.
- Bookmarks are stored in Android's built-in SQLite.
- Gradle with Android Gradle Plugin 8.13.1, Kotlin 2.2.20, compile/target SDK 37, JDK 17.
- AI: Google Gemini over HTTPS.

## How to build

Requirements: JDK 17 and the Android SDK.

```
cd android
./gradlew assembleDebug        # on Windows: gradlew.bat assembleDebug
```

The APK is written under `android/app/build/outputs/apk/debug/`.

To try the screen in a browser with a pretend phone and a pretend AI: `node tools/harness.js` (serves `shared/app.html` locally). `node tools/test_core.js` runs the core tests.

## Project structure

```
shared/app.html    the whole screen and AI logic
android/           Android app (MainActivity, SQLite store)
tools/             browser test harness and tests
docs/design/       design notes
```

## Privacy

- Your bookmarks live only on your phone. No accounts, ads or analytics, and Android cloud backup is turned off for the app.
- For AI sorting, the app sends each link's title, folder and address (without the part after `?` or `#`) to Google Gemini. From your notes, only the `@AI` instructions are sent.
- On Gemini's free tier, Google may use what is sent to improve its products. You are asked to confirm before the first AI run.
- Your key stays on your device and is used only to talk to Google Gemini. The app's only network permission is for this.

## License

All rights reserved.