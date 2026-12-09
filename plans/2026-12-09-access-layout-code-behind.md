---
name: Access layout code behind
state: complete
version: 1
---

## Goal

`unifiedparser` measures the code after `CodeBehindForm` / `CodeBehindReport` in an Access `.form` or `.report` as the
file's own VBA, so a layout exported with `SaveAsText` alone, without a separate `Form_<name>.cls`, shows its code
(it reported rloc 0 and loc only up to `CodeBehindForm`). Metrics stay file-wise: when a `Form_<name>.cls` is
exported as well, both files count the code.

## Tasks

### 1. Split the export into layout and code behind
- `LayoutReader` keeps reading the layout up to `CodeBehind…`; the text after it becomes the layout's code behind
- a layout without `CodeBehind…` stays as it is today

### 2. Measure the code behind as VBA
- `AccessLayoutComposer` adds the code behind to the file's metrics as a `.cls` with the same text would have them:
  rloc, comment_lines, number_of_functions, complexity, the per-function metrics
- loc is the whole file, not the layout part
- the identifiers and strings of the code behind join the layout's texts

### 3. Tests and findings
- tests (TDD): a form with code behind, a report with code behind, a layout without it, UTF-16 with code behind
- adjust the tests and `sample-projects/vba/FINDINGS.md` rows that expect loc "up to `CodeBehindForm`" (`frmCreature.form`
  117) and rerun the VBA sample
- `analysis/CHANGELOG.md`, Fixed: the code behind an exported Access form or report counts in its metrics

## Steps

- [x] Complete Task 1: Split the export into layout and code behind
- [x] Complete Task 2: Measure the code behind as VBA
- [x] Complete Task 3: Tests and findings

## Notes

- Open question, not part of this plan: dependency edges from the code behind. `dependencyparser` reads a form's code
  from `Form_<name>.cls` (`AccessObjectFiles`), so calls in a `.form`'s code behind (`DoCmd.OpenForm "frmCreature"`)
  give no edge yet. With both files present, the edges must come from one of them only, or every dependency doubles.
- Result: `frmCreature.form` adds the 22 lines of `Form_frmCreature.cls` without its class header; a layout without
  code no longer counts a line after its last (`sfrmSpeeds.form` 34, `rptBestiary.report` 57); dependency edges of the
  sample unchanged
- Folder sums count the code twice when both files exist; that is the export as it is on disk, not a measuring error.
