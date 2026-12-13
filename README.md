# Bookmark Brain

One tidy, searchable library for your messy pile of bookmarks, on Android and Windows.

**Status: early Android test version. No public download yet.** The Windows program and phone–PC sync are still to be built.

## Features
- Search, filter, notes, add and edit bookmarks.
- Sort by hand with your own categories. No account or key needed.
- **AI sorting (optional):** add your own free Google Gemini key ([get it here](https://aistudio.google.com/app/apikey)). The AI suggests categories from your bookmarks, you edit and approve them, then it sorts.
- Import and export standard bookmark HTML files.
- Sync between phone and PC over your home Wi-Fi.
- Android: save a link with "Share". Windows: reads Chrome, Edge and Brave bookmarks without changing them.

## Special feature: tell the AI what to do, link by link
Write an instruction in any bookmark's note, and the AI follows it for that link when sorting.

- Put it in quotes, starting with `@AI`, anywhere in the note: `for my trip "@AI move to Travel and add tag goa"`
- Or start the whole note with `@AI`, without quotes: `@AI put this under Recipes`

The AI can change that link's category, tags, summary or title, or hide it. Once done, the instruction disappears and your own words stay.

### Examples

| Note on a bookmark | What the AI receives |
|---|---|
| `useful for thesis "@AI add tag thesis"` | Only `add tag thesis` |
| `@AI put this under Recipes` | The whole note |
| `ask Ravi about @AI tools` | Nothing, because it is neither quoted nor at the start |

## Your privacy
- For AI sorting, the app sends each link's title, folder and address (without the part after `?` or `#`) to Google Gemini. From your notes, only the `@AI` instructions are sent.
- On Gemini's free tier, Google may use what is sent to improve its products.
- Your key stays on your device. No accounts, ads or analytics.
