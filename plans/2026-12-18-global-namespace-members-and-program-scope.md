---
name: Global namespace members and program-scoped globals
state: complete
version: 1
---

## Goal

Stop the dependency parser from drawing edges to a project global the compiler would never use: close decision 16
(`Intl.Collator` beside a project `declare global { namespace Intl { … } }`) and make a global visible only within its
TypeScript program, without slowing the parser down.

## Tasks

### 1. TSE: members of an ambient namespace are exported
- In an ambient context (`declare global`, `declare namespace`, `declare module`) a namespace without an
  `export { … }` / `export =` statement exports every member, as the compiler's binder does.
- A value use `G.a.b` whose root no module binding binds keeps its member chain, like a type use already does.

### 2. Parser: `p.N` on a project global namespace (decision 16)
- `GlobalDeclarations` keeps the members of global namespaces and which declarations are namespaces.
- `GlobalUses` walks the chain: a namespace that declares `N` descends, one that does not draws no edge, any other
  declaration is the use.

### 3. Parser: globals are scoped by program
- A global counts for a file only when both share the nearest `tsconfig.json`/`jsconfig.json` at or above them below
  the analysis root, or both have none; looked up from the project listing once per root.
- Over-approximation stated in the docs: files a config pulls in from outside its folder lose their globals.

### 4. Docs, probes, changelog
- `typescript.md`: rule 3, decision 16 marked done, new decision for program scope; probe table.
- Probes: close `spec-global-namespace-runtime-member` gap, add a program-scope probe.
- `analysis/CHANGELOG.md` entry.

## Steps

- [x] Complete Task 1: TSE ambient namespace members and value chains
- [x] Complete Task 2: decision 16 in `GlobalUses`
- [x] Complete Task 3: program-scoped globals
- [x] Complete Task 4: docs, probes, changelog
- [x] Run all checks, regenerate the map and verify the cross-folder edges are gone and the timing is unchanged

## Notes

- Speed: everything new is read once per analysis root next to the existing global scan; per use only map lookups.
  `dependencyparser .` on this repo: 4.5-4.8 s before and after.
- Verified on this repo: the three visualization -> sample-projects edges are gone; no other edge changed.
- The free-chain logic lives in TSE `FreeMemberChains`, as `UsedTypeExtractor` would exceed the gate's complexity.
