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
