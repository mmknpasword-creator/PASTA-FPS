# Gaming Space (Phase 2)

Status: **written, not compiled, not run on a device.**

## What the user can do
- See the game library in a list, sorted by label.
- Search by label or package name (case-insensitive).
- Filter by All, Favorites, Recent (last launched, newest first), or a custom category.
- Add an app from the installed list. The sheet shows apps Android reports as games first.
- Remove a game from the library after a confirmation dialog. The app is **not** uninstalled.
- Mark or unmark favorites.
- Launch a game. A successful launch is recorded in the usage history.
- Edit a game profile: category, performance mode, and notes. The profile is saved locally.
- Create and delete categories. Deleting a category keeps its games and clears their category.

## Installed-app discovery
- Uses `PackageManager.queryIntentActivities` with `ACTION_MAIN` + `CATEGORY_LAUNCHER`.
- The manifest declares a matching `<queries>` entry, which is the official Android 11+ mechanism.
- `QUERY_ALL_PACKAGES` is **not** requested.
- "Suggested" is shown when `ApplicationInfo.category == CATEGORY_GAME` or `FLAG_IS_GAME` is set. Developers set these, so the suggestion can be wrong or missing.

## Package-visibility limitations
- Apps without a launcher activity are not listed. Examples include background-only apps and some TV-only components.
- `getLaunchIntentForPackage` returns null both when a package is not installed and when Android hides it. The UI reports both as "not visible".
- Apps hidden by the system or by device policy cannot be listed or launched.
- A game that is not listed cannot be added manually. Manual entry by package name would need a visibility grant that this phase does not request.

## Profiles: what is and is not applied
- Performance mode, category, and notes are **stored only**.
- Game Turbo (a later phase) will apply performance modes. The UI says this explicitly, and no mode currently changes device behavior.

## Not in this phase
- No FPS, temperature, or CPU readings.
- No floating panel, no Game Focus, no Do Not Disturb.
- No Shizuku, no screen translation, no game-specific system changes.
