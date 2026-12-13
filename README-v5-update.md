# Mentat Studio v5 — selective context

Patch for v4 (artifact payload). Apply at the repository root. It does not change `applicationId`, Gradle dependencies, GitHub Actions, APK signing, package names, or the SharedPreferences store name. GitHub repository and release asset names stay unchanged to preserve the Obtainium source. The launcher name, root project name, main screen and Markdown export branding are now Mentat Studio.

## Context selection

Open the session menu ⋮ → «Контекст промпта», or expand the final prompt and tap «Контекст (N)». The dialog lists approved artifacts grouped by their original stages, with names, source metadata, text snippets, tri-state stage selection and all/none shortcuts. The character count is the formatted selected artifact context (not total prompt length or tokens).

Newly initialized stages default to all approved prior artifacts. Selection is local to the current stage: later stages start with all eligible approved artifacts. Empty selection is allowed; the task remains in the prompt. Selection order is normalized to the original protocol and artifact order, with original numbering retained even when some artifacts are omitted. Draft results are never passed to the next operation.

Changes are applied only on «Перебудувати». This replaces the final prompt using the original operation template, including any manual edits; it does not modify output artifacts. Cancel leaves both prompt and selection unchanged. Approved inputs are snapshotted separately from draft inputs and restored along with approved texts. Existing downstream invalidation policy is unchanged: altering a previously approved output and approving it resets later stages after confirmation, even if only a subset of inputs was used.

## Data migration

Storage schema 4 uses `ArtifactRef(stageIndex, artifactId)` for draft and approved input selections. Versions 1–3 are decoded and former whole-stage selections resolve to all approved artifacts in those stages. IDs and existing final prompts are retained (IDs for legacy v1/v2 artifacts are generated as before). Prompts are not regenerated during migration. First save retains the original legacy JSON under `data_vN_backup`. The older application does not understand schema 4: export important sessions before installing. Do not uninstall the application to update it.

## Launcher

Native adaptive icon (dark violet background, three lavender layers and central node). Resources for API 26+ and monochrome themed icon for API 33+. No external image or icon library needed.

## Tests

Passed in Kotlin/JVM: `RuntimeTest`, `MultiArtifactTest`, `ArtifactMetadataTest`, `SelectiveContextTest`. These test selection, deduplication, canonical ordering, preservation of original numbering, metadata, approved-only context, restoration, invalidation and Markdown export.

`tests/persistence/StorageMigrationTest.kt` updated for v1/v2/v3 → v4 and selection round-trip, but not executed here (real org.json jar unavailable and Maven access blocked). Android build/UI and Android migration not tested here (SDK unavailable). The existing GitHub workflow is not modified.

To run JVM tests (requires kotlinc and Java, from project root in bash):

```bash
p=app/src/main/java/ua/mentalruntime
kotlinc "$p/Runtime.kt" "$p/Artifact.kt" "$p/ArtifactContext.kt" \
  tests/RuntimeTest.kt tests/MultiArtifactTest.kt tests/ArtifactMetadataTest.kt tests/SelectiveContextTest.kt \
  -include-runtime -d /tmp/mentat-core-tests.jar
for test in RuntimeTest MultiArtifactTest ArtifactMetadataTest SelectiveContextTest; do
  java -cp /tmp/mentat-core-tests.jar "ua.mentalruntime.${test}Kt" || exit 1
done
```
