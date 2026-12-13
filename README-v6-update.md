# Mentat Studio v6 — Execution Rounds

Patch for v5 (Selective Context). Apply at the repository root. The patch changes Kotlin files only, plus JVM tests and this README. No Gradle, signing, workflow, package ID or icon changes.

## Workflow

1. Use the initial input prompt with multiple AI executors, adding each result from the clipboard or the full-screen artifact editor.
2. Expand «Артефакти» and tap «+ Раунд», or expand «Вхідний промпт» and tap the plus beside the round selector.
3. Select a preset such as «Унікальні ідеї», edit the title and instruction, and select specific inputs from preceding stages and earlier rounds of the current stage.
4. Generate the input prompt. Edit, copy or share it as usual. The initial prompt and existing artifacts remain unchanged.
5. Paste the new result while the desired round is active. Its round ID and the saved input prompt at the time of adding are recorded.
6. Use «Вихід N/M» in the artifact card to choose which artifacts are passed to later stages. All are selected by default; new artifacts are selected by default even after manual selection. Excluded artifacts remain in the stage and export. At least one output is required to approve the stage.

The initial round is represented by the existing stage prompt, with ID `initial`. Additional rounds are stored separately. Existing round prompts are edited via the normal full-screen editor; «Контекст» opens the round constructor. A round cannot consume its own output or a later round's outputs. Rebuilding an existing round replaces its prompt, not its existing artifacts. Previously generated prompts do not change automatically. If previous-stage selection matches the initial round, its manually edited prompt is reused; otherwise the initial template is rendered using the selected inputs, without its manual edits. This is explained in the constructor.

Nine built-in presets (including custom instruction) can be edited per round. A separate persistent editable preset library is not part of this update.

## UI

Execution screen has no separate app toolbar. Protocol header contains the close (X) and overflow controls. Markdown export is in overflow. Other session views retain a compact title row. Main library navigation and the bottom approval action remain unchanged. The prompt card is titled «Вхідний промпт», with the active round shown even when collapsed. Artifact tiles show their round and output/internal status.

## Data

Storage version 5 reads versions 1–4. Existing artifacts are assigned to the initial round; no provenance is invented for old artifacts. Legacy raw storage is backed up on the first save. Approved output artifacts and the complete approved workspace (including internal artifacts and rounds) are saved separately, so restore returns the complete approved workspace. Input references use existing stable artifact IDs. Downstream numbering follows the full approved artifact set. Export includes round prompts and internal artifacts. Per-artifact source prompt snapshots are stored locally, not injected into downstream contexts.

Previous destructive invalidation policy remains: changing the approved output set/content may reset later stages after confirmation. Editing only internal artifacts without changing outputs does not reset later stages. Incremental stale-state propagation is not implemented.

## Verification

Passed: RuntimeTest, MultiArtifactTest, ArtifactMetadataTest, SelectiveContextTest, ExecutionRoundTest on JVM. StorageMigrationTest extended for round/output persistence, but not executed because a real org.json JAR is unavailable. Android compilation and device UI testing not performed in this environment. Export important sessions before installing.
