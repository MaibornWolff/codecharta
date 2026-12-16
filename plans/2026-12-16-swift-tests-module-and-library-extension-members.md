---
name: Swift test module and members of library-type extensions
state: complete
version: 1
---

## Goal

A check of the Swift dependency lens on a real SwiftUI app found two gaps: without a `Package.swift`, a stub a test
declares in place of a library type took the tested code's uses of that type, and members the project adds to library
types (SwiftUI modifiers, styles, environment values) drew no edge. Close both with deterministic rules.

## Tasks

### 1. Test module without a target
- A file below a `Tests` folder that no target holds belongs to `<root>Tests`, which sees the root module as if imported
  and which no module sees

### 2. Members of library-type extensions (decision 9, library types only)
- The extractor reads every name after a dot or in a key path as a member use, `self.name` with its receiver
- A member use means every extension of a library type in scope that adds the name, at the file of that extension
- A use can name the files it means, so the copy rule does not pick another extension of the same library type
- `self.name` of a project type that declares `name` means that member

### 3. Docs and probes
- `swift.md` modules 2, extensions, not supported, decisions 1 and 9; probes for both rules

## Steps

- [x] Complete Task 1: Test module without a target
- [x] Complete Task 2: Members of library-type extensions
- [x] Complete Task 3: Docs and probes
- [x] Run ktlintCheck, all analysis tests, the gate, and the real-project check again

## Notes

- Decided with Christian on 2026-12-16: library types only; extensions of project types keep decision 2
- A member of a library-type extension called without a dot from another extension of that type stays unsupported
