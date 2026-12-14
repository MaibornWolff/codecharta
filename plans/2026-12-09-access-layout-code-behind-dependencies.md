---
name: Access layout code behind dependencies
state: complete
version: 1
---

## Goal

`dependencyparser` draws the edges of the code after `CodeBehindForm` / `CodeBehindReport` when the run has no
`Form_<name>` / `Report_<name>` class module: the layout then is the form's code module. With the module exported as
well, nothing changes, so no edge is drawn twice.

## Tasks

### 1. Read the code behind for dependencies
- `TreeSitterDependencies.accessLayout` also hands over what the code behind declares and names, read as a VBA class
  module (`vbaModule` on the code behind)

### 2. The layout as the form's module
- `AccessLayoutAnalyzer`: without a code module, the layout's leaf also uses what its code behind names, looked up with
  the code behind as its own module (a routine of its own means the layout, no self edge)
- `VbaLookup`: a name of the form's module (`Form_frmOrders.Refresh`, `Form_frmOrders` as a type) means the layout
  when the run has no such module, as `Forms!frmOrders` and `DoCmd.OpenForm` do already
- a run with the module: the layout keeps ignoring its code behind

### 3. Spec, tests and docs
- tests (TDD) in the excavation site and the dependency parser
- regression probe `sample-projects/regression/vba/spec-access-code-behind/` with `expected.txt`: a form and a report
  with code behind and no module, a module calling into the form's module, a form with both
- `vba.md`, Access forms and reports: replace "the layout does not read it" by the rule above; adjust the comment line
  of `spec-access-layouts/expected.txt`
- `analysis/CHANGELOG.md`: rewrite the unreleased code-behind entry to cover `dependencyparser` too

## Steps

- [x] Complete Task 1: Read the code behind for dependencies
- [x] Complete Task 2: The layout as the form's module
- [x] Complete Task 3: Spec, tests and docs

## Notes

- Follows `2026-12-09-access-layout-code-behind.md` (metrics).
- A form exported both ways keeps its edges at `Form_<name>.cls`; the layout's code behind is ignored there, so the
  edges stay single, unlike the metrics, which count per file.
- Result: probe `spec-access-code-behind` passes as expected (usage of `New` kept, the module-name lookup, no edge from a
  layout whose module is exported); decision 11 in `vba.md`; the VBA sample's edges unchanged
- Test content comes from the sample projects' own domain only, never from a customer file.
