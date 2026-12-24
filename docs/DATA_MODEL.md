# Local data model (Room, schema version 1)

Database file: `pasta_fps_library.db` (app-private storage). Schema JSON is exported to
`core/data/schemas/` at build time (`exportSchema = true`). That folder is empty until the first build runs.

| Table | Columns | Notes |
|---|---|---|
| `categories` | `id` (PK, auto), `name` (unique index) | Names are checked case-insensitively before insert. |
| `library_games` | `packageName` (PK), `label`, `addedAt`, `isFavorite`, `categoryId` (FK → categories, ON DELETE SET NULL), `performanceMode`, `notes`, `lastLaunchedAt`, `launchCount` | Profile fields are columns on the game row (one row per game). |
| `launch_events` | `id` (PK, auto), `packageName` (indexed), `launchedAt` | One row per launch, kept as usage history. Deleted when the game is removed. |

## Limits enforced in code
- Category name: 1–40 characters after trimming.
- Profile notes: up to 500 characters.
- Blank package names are rejected (`INVALID_INPUT`).

## Migrations
None yet. Version 1 is the first schema. Any future change must bump the version and add a tested migration, using the exported schema JSON.
