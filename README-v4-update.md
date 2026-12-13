# Mental Runtime — UI v4 / Artifact metadata

## Installation

Apply over UI v3 (`mental-runtime-ui-v3-multi-artifacts.zip`). Unzip into repository root, commit and push. No Gradle configuration, application ID, signing or GitHub workflow changes. The existing top-level library navigation (Sessions / Protocols / Operations) remains; only the navigation inside an active session is removed. The approval button remains fixed at the bottom.

## UI

- The session overflow menu contains Execution, Session artifacts, Template, Settings, plus previous share/context actions. Back from a secondary screen returns to execution.
- Artifact attachment strip: horizontal scroll, document icons and titles, optional executor/model line. The add and clipboard buttons stay fixed at the right. Tap an artifact to open its full-screen Markdown editor. Clipboard creates a separate artifact immediately. Copy, share and delete are in the editor menu; deletion requires confirmation.
- The Info button / Metadata action opens optional title, executor, model and comment fields. Apply changes in that dialog, then Save in the editor. Cancel/Back checks both metadata and body changes. Empty text cannot be saved. No automatic executor/model detection.
- The full session artifact overview also displays the metadata. Empty title uses the numbered fallback.

## Model and persistence

`Artifact.kt` contains immutable artifact and metadata records. An artifact has an ID, text, title, executor, model and comment. IDs survive edits and persistence. Approved snapshots remain unchanged while drafts are edited. Nonempty metadata is included in numbered downstream context and Markdown export; no metadata means the previous output format is unchanged. Metadata edits therefore require reapproval and use the existing downstream invalidation rules (with confirmation). Existing generated prompts are not automatically rebuilt on migration.

Storage schema v3 accepts legacy v1 (single strings) and v2 (string arrays), converting them to typed artifacts, preserving draft and approved text separately. IDs are shared by legacy draft/approved entries at the same position, so previously clean stages remain clean. A backup of the old JSON is kept under `data_v1_backup` or `data_v2_backup` in the original SharedPreferences at first write. Old APKs cannot read schema v3. Export important sessions before updating.

## Tests

From repository root, run (JDK + Kotlin compiler):

```bash
SRC=app/src/main/java/ua/mentalruntime
kotlinc "$SRC/Artifact.kt" "$SRC/Runtime.kt" tests/RuntimeTest.kt tests/MultiArtifactTest.kt tests/ArtifactMetadataTest.kt -include-runtime -d /tmp/runtime-tests.jar
for t in RuntimeTest MultiArtifactTest ArtifactMetadataTest; do
  java -cp /tmp/runtime-tests.jar ua.mentalruntime.${t}Kt || exit 1
done
```

For persistence tests, use a real JVM `org.json` library (not the SDK stub) as `JSON_JAR`:

```bash
kotlinc -cp "$JSON_JAR" "$SRC/Artifact.kt" "$SRC/Runtime.kt" "$SRC/PersistenceCodec.kt" tests/persistence/StorageMigrationTest.kt -include-runtime -d /tmp/storage-tests.jar
java -cp "/tmp/storage-tests.jar:$JSON_JAR" ua.mentalruntime.StorageMigrationTestKt
```

Android SDK/device testing is not available in the patch generation environment. Use the existing GitHub Actions workflow and verify migration, editor and clipboard on a device.
