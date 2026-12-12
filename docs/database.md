# Room storage and migrations

The database starts at schema version 1, with four tables.

| Table | Contents |
|---|---|
| `bills` | Stable ID, unique display number, timestamps, edit revision, customer and notes, currency, decimal calculation snapshot, payment direction, saved state |
| `bill_items` | Stable row ID, indexed parent ID with cascading delete, row position, quantity, unit, price mode, unit price, rounded total, optional original text |
| `app_settings` | Singleton language, currency, number style, selected speech model and model status |
| `bill_number_counter` | Singleton next available bill number. Deleting a bill does not reuse its number |

Money and quantities are canonical decimal strings. The repository stores the calculation snapshot with the line items in the same transaction. Reopening a record displays that snapshot. An explicitly saved edit recalculates the bill and updates its revision. Edits and deletions are rejected when the expected revision differs from the stored revision. Duplicates receive new item IDs, a bill ID, and a number on save.

Version 1 has no predecessor. The Room Gradle plugin points to `app/schemas`. Capture the first generated JSON schema and commit it as text during an authorized build phase. Before any schema change, bump the version and add explicit migrations or reviewed Room auto-migrations with tests against each supported prior schema. Keep the schema snapshots and preserve stable IDs, existing item order, currency, and historical arithmetic. The database builder leaves destructive fallback disabled.


The [instrumentation test](../app/src/androidTest/java/com/awasigogera/voicecalculator/RoomHistoryTest.kt) uses an isolated database. It covers close and reopen, preference persistence, revision conflicts, rollback on duplicate row IDs, cascading deletion and monotonic numbering. Execution awaits separate authorization.

Schema 2 adds a singleton JSON workspace, nullable receipt shop information, the original percentage input and the explicit rate denominator. Migration 1→2 leaves existing discounts fixed and reads a null denominator as the historical item unit. The workspace contains the current draft, pending review rows and original phrases, typed text, favorites, and draft start time. Checkpoints use one Room write and do not allocate a bill number. Saving a bill and replacing its workspace snapshot use one transaction.

History backup version 1 contains saved bill headers and rows. It excludes the current workspace and settings. Import is limited to 16 MiB and checks identifiers, bill numbers, row positions, decimal totals and foreign keys before presenting a preview. Merge keeps matching IDs, allocates a new number on a number collision and preserves existing bills. Replace requires explicit selection. The Room transaction rolls back any failed insert. Protect exported JSON as a readable copy of customer data.

Section 25 cross-check: provisional speech has no persistence path. Only accepted text, pending review rows and the real draft use the workspace checkpoint. The singleton checkpoint and accepted bill snapshot retain the schema 2 transaction design. No migration or backup format changes are needed for this milestone.
