---
name: VBA sample project
state: complete
version: 1
---

## Goal

Give VBA, VB6 and Access the "Cellars and Centaurs" sample project every other language has, run the three parsers
on it and write down in `FINDINGS.md` what they get right and wrong. Task 2 of
`2026-11-30-all-three-lenses-for-every-language.md`.

## Tasks

### 1. Project
- `sample-projects/vba/access/` as the export `CodeChartaExport.bas` writes: `vba/` modules, classes and form modules,
  `forms/`, `reports/`, `macros/`, `queries/`; Windows line endings and code page, one layout in UTF-16 as Access
  writes it
- the shared domain model in VBA's terms (classes, `Implements`, standard modules, enums), the stress constructs the
  language has, `EncounterResolver` and `EncounterEdgeCases`, the German type, a Rubberduck test module
- `sample-projects/vba/vb6/`: one VB6 form with a module
- expected metrics and edges written into `FINDINGS.md` before the first run

### 2. Runs and findings
- run `unifiedparser`, `dependencyparser` (with and without tests) and `domainlanguageparser` as the README says
- `FINDINGS.md` after the README template; add `vba` to the README's language lists

## Steps

- [x] Complete Task 1: Project
- [x] Complete Task 2: Runs and findings

## Notes

- No change under `analysis/` or `visualization/`: findings are reported, not fixed
- result: dependency 90 / 90 file edges, but the test module is no test (86 expected without it); `EncounterResolver`
  15 / 20 / 5 against 14 / 19 / 5 (`Case Else`); 17 / 7 domain words
- the verdict items carry no decisions yet
