---
name: Swift dependency lens passes the quality gate
state: complete
version: 1
---

## Goal

CI fails `ccsh gate analysis` on the Swift dependency lens branch: `SwiftIndex.kt` has complexity 107 (max 99) and
`TreeSitterDependencies.kt` has 26 comment lines (max 23). Bring both under their limits without raising them.

## Tasks

### 1. Split the type registry out of SwiftIndex
- Move the per-type facts (nested types, members, inheritance clauses, supertypes) and their lookups into a class of
  their own; `SwiftIndex` keeps the name lookup

### 2. Shorten the comments of TreeSitterDependencies
- Point the multi-line KDocs at their model types instead of restating them

## Steps

- [x] Complete Task 1: Split the type registry out of SwiftIndex
- [x] Complete Task 2: Shorten the comments of TreeSitterDependencies
- [x] Run ktlintCheck, the DependencyParser and excavation site tests, and the gate
