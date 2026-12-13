# Mental Runtime: UI v3 / multiple artifacts

Patch for Execution UI v2. Extract into repository root. Only changed/new Kotlin files, tests and this README are included. No changes to build.gradle.kts, GitHub Actions, app ID, version, signing or permissions.

## Behavior

- Compact protocol and stage stepper in one card; no duplicated operation chip or approved counter.
- All three content cards are collapsible. Task and prompt start collapsed, artifacts start expanded on a new stage. Copy prompt directly from its header.
- Add a new artifact in the full-screen editor, or add clipboard content as a separate artifact. Edit/preview/copy/delete each independently. Empty new artifacts are rejected. Deletion requires confirmation. Numbering is per stage, based on current order (renumbered after deletion).
- Approve all current artifacts together. Subsequent newly generated/rebuilt prompts include every approved artifact from each selected previous stage, numbered and grouped by operation. Prior stage selection is unchanged. Unapproved drafts are excluded.
- On editing a previously approved stage, old approved artifacts remain available until re-approval. Re-approval of changed outputs requires confirmation before resetting subsequent initialized stages, as in v2. Restore approved texts restores the whole list, prompt and context selection.
- Artifacts tab and Markdown export retain separate artifact numbering.

## Data migration

JSON schema 2 replaces `draft` and `approved` strings with `draftArtifacts` and `approvedArtifacts` arrays; a null approved list means not approved. V1 loads automatically. Each nonempty legacy draft/approved string becomes one artifact, preserving literal text. Existing generated prompts are intentionally kept exactly as saved (use Context / Rebuild to regenerate if needed; rebuilding overwrites manual edits). The first save of v2 also retains original v1 JSON in the private SharedPreferences key `data_v1_backup` (no in-app restore tool yet). No data deletion or uninstall required to update with the same signing key. Export important sessions to Markdown before updating; the old app does not read schema 2, so downgrading is not supported.

## Files

- `Runtime.kt` — stage lists, artifact operations, approval, prompt rendering, export.
- `Store.kt` — local save and v1 backup.
- `PersistenceCodec.kt` (new) — versioned JSON serialization/migration.
- `ui/session/ProtocolHeader.kt` — compact stage card.
- `ui/session/SessionComponents.kt` — shared collapsible cards and prompt controls.
- `ui/session/StageArtifactsCard.kt` (new) — individual artifact actions.
- `ui/session/SessionScreen.kt` — state and navigation, approval and editor integration.
- `ui/session/SessionTabs.kt` — artifacts and context views.
- `tests/RuntimeTest.kt` (updated), `tests/MultiArtifactTest.kt` (new), `tests/persistence/StorageMigrationTest.kt` (new).

## Tests

From the project root, with Kotlin CLI and JDK:

```sh
kotlinc app/src/main/java/ua/mentalruntime/Runtime.kt tests/RuntimeTest.kt tests/MultiArtifactTest.kt -include-runtime -d /tmp/mental-runtime-tests.jar
java -cp /tmp/mental-runtime-tests.jar ua.mentalruntime.RuntimeTestKt
java -cp /tmp/mental-runtime-tests.jar ua.mentalruntime.MultiArtifactTestKt
```

Optional persistence test (requires a real JVM org.json jar, not android.jar):

```sh
kotlinc -cp /path/to/json.jar app/src/main/java/ua/mentalruntime/Runtime.kt app/src/main/java/ua/mentalruntime/PersistenceCodec.kt tests/persistence/StorageMigrationTest.kt -include-runtime -d /tmp/mental-runtime-storage-tests.jar
java -cp /tmp/mental-runtime-storage-tests.jar:/path/to/json.jar ua.mentalruntime.StorageMigrationTestKt
```

Device smoke test: open existing session, verify its artifacts, add two new artifacts, edit one, approve, inspect numbering in next prompt, reopen previous stage, edit and cancel invalidation, restore, export. Test collapsed cards, clipboard and full-screen editor.

Verification in preparation environment: both pure Kotlin runtime test suites passed. Android SDK and real org.json JVM dependency unavailable; Android build, UI and migration test not executed.
