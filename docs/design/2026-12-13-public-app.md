# Bookmark Brain (public app): design

Status: **waiting for the owner's approval**. No app code until then.

## Intent
A lightweight bookmark library for anyone with a messy pile of bookmarks: an Android app (APK) and a Windows program, each useful alone. AI sorting with the user's own free Google Gemini key is the headline feature, and it is optional. Distributed as a public download first; Google Play later, after the owner registers as a developer.

## Approaches considered
| Approach | Trade-off | Verdict |
|---|---|---|
| A. Reuse the existing Android app and PC tool, share one HTML screen and AI code, pack the PC tool into one `.exe` | Most code already works; unsigned `.exe` can trigger warnings | **Chosen by owner** |
| B. A single HTML file for Windows | Lightest, but manual export and no Wi-Fi sync | Not chosen |
| C. Rewrite both | Tidier, far more work | Not chosen |

## Version 1.000
**Both apps**
- Library: search, filter by category and source, notes, add, edit, hide.
- Manual sorting and category management (add, rename, delete) without any key.
- AI setup: "Get your free key" link to `https://aistudio.google.com/app/apikey`, paste, "Verify & Save Key", "Clear".
- AI sorting: (1) the AI proposes 8 to 20 categories from the user's bookmarks; (2) the user renames, removes, adds and approves; (3) bookmarks are sorted in batches, with tags and a short summary. Progress is saved after each batch, so a quota stop can be resumed. New bookmarks later use the approved list.
- Import a browser bookmarks HTML file. Export the library as a bookmarks HTML file, so users are never locked in.
- Wi-Fi sync and bundle files between phone and PC, including the category list.

**Android only:** "Share" a link into the app.
**Windows only:** reads Chrome, Edge and Brave bookmarks directly (read-only).

**Not in 1.000:** Google Drive copy, other AI providers, Hindi or other languages, accounts, ads, payments.

## Special feature: "@AI" instructions in notes
A user can tell the AI how to sort one particular link by writing it in that link's note.

| Note | Sent to the AI as the instruction | Left in the note afterwards |
|---|---|---|
| `useful for thesis "@AI add tag thesis"` | `add tag thesis` | `useful for thesis` |
| `@AI put this under Recipes` (starts with @AI, no quotes) | the whole note | (empty) |
| `ask Ravi about @AI tools` (@AI neither quoted nor at the start) | nothing | unchanged |

- Quotes (straight `"` or curly) mark where an instruction starts and ends, and `@AI` inside them is required. Only the quoted part is sent. Several quoted instructions are all sent.
- Without quotes, the note counts only if it starts with `@AI` (leading blank spaces ignored); then the whole note is the instruction.
- It goes with that link in a field named `User_Instruction_For_This_Specific_Link_for_sorting`, and overrides the AI's own choice for that link.
- The AI may change only that link's category, tags, summary, title, or hide it. A category that the instruction names and that does not exist is created. Nothing is ever deleted.
- A link with a new instruction is sent again on the next AI sort, even if already sorted. Instructions are also considered when categories are first proposed.
- Done: the instruction is removed and the user's other words are kept. Unclear or impossible: it stays, and the app says why.
- Titles and folder names from websites are treated as data only; instructions are taken from the user's note field alone.
- Without a key the notes stay as ordinary text.

## Privacy rules (must hold)
- Before the first AI run, show what is sent and that Google may use free-tier content to improve its products; the user confirms.
- Sent per bookmark: title, folder, and the link **without** its query string and `#` part (these often hold private tokens). Notes are not sent, except the "@AI" instructions below.
- The key is stored only on the device (Android: app-private storage, no backup; Windows: encrypted for the Windows user). It goes only in the `x-goog-api-key` header over HTTPS and never into sync, export or logs.
- No analytics, no server of ours.
- The owner's personal bookmarks, data and tokens never enter this repository.

## How it is built
```
shared/app.html     one screen + AI code, used by both apps
android/            Kotlin WebView shell (from bookmark-brain-android)
windows/bb.py       local helper (from bookmark-brain), opens an Edge app window
```
- Android app id: `com.vinyasvastha.bookmarkbrain` (permanent once on Play; separate from the owner's personal app, so both can be installed). minSdk 26, targetSdk 37.
- APKs are signed with a release key from the first public download, so updates install over the old app. The key file stays outside the repository and needs the owner's backup.
- AI: Gemini with the two-model fallback and readable error messages used in OPD Clinic Record. Model names are re-checked before building.
- Windows: Python standard library; data in `%LOCALAPPDATA%\BookmarkBrain`. The page asks the helper to call Gemini, so the key never reaches the page. Sync uses its own ports so it does not collide with the personal tool.
- **New build dependency:** PyInstaller, only to make the `.exe` (build with `uv --python 3.12`, cache on D:).
- No third-party libraries inside either app.

## Build order (each step testable)
1. Shared screen + Android app: library, manual categories, HTML import/export.
2. AI key and AI sorting.
3. Windows program and `.exe`.
4. Phone and PC sync.

## Done when
On a phone and a PC with no earlier data: import an HTML file, save a key, approve proposed categories, sort, search, sync both ways, and export. Without a key everything except AI sorting works.

## Open before public release (not before building)
- Download page: this repository is private, so the files need the owner's website or a public downloads-only page.
- Google's developer verification rules for installs outside Play, as they apply in India at release time.
- Play Store later: developer account, privacy policy page, app bundle (`.aab`), current target SDK rule.
