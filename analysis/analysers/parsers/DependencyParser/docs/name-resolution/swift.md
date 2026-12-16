# Name resolution: Swift

Follows The Swift Programming Language, chapters "Declarations" (extensions, nested types, attributes), "Access
Control" and "Lexical Structure", and the target layout of the Swift Package Manager. The rules shared by every
language are in [README.md](README.md).

## Modules

Inside a module every file sees every declaration of the module's other files without an import; an `import` only
reaches into another module. The module therefore decides what a name means (decision 1).

1. Every `Package.swift` of the analysis root is read for its targets (`.target`, `.executableTarget`, `.testTarget`,
   `.macro`, `.plugin`). A target's folder is its `path:` below the package's folder, else `Sources/<name>`,
   `Source/<name>`, `src/<name>` or `srcs/<name>`, the first that exists, and `Tests/<name>` for a test target,
   `Plugins/<name>` for a plugin. Its module name is the target name with each character that cannot stand in an
   identifier written `_`, as SwiftPM does.
2. A file belongs to the target whose folder holds it, of the package nearest above it. A file no target holds belongs
   to the module named after the analysis root folder, or below a `Tests` folder to its test module `<root>Tests`, which
   sees the root module as if it imported it and which no module sees (decision 1).
3. `Package.swift` itself is a manifest compiled on its own: it declares nothing and draws no edge (decision 5).

Swift names are not checked against the `dependencies:` of a target: `import M` means the project module `M` whether or
not the target depends on it, as a Rust crate name does (rust.md decision 9).

## Declarations

- A class, struct, enum, protocol, actor, type alias, function, macro, `let` or `var` declared at the top level of a file
  has the logical path module plus name: `CellarsAndCentaurs.Creature`. Folders carry no namespace.
- A type declared inside a type or an extension has the path of that type plus its name, `CellarsAndCentaurs.DTO.Creature`
  for `struct Creature` in `enum DTO` or in `extension DTO`, and is a leaf of its own whose uses are only its own
  (kotlin.md decision 1). Members, enum cases, associated types and everything inside a function belong to the
  declaration around them; a type declared inside a function body is no target (rust.md decision 8).
- A `private` or `fileprivate` top-level declaration is visible only in its own file; `internal`, `package`, `public` and
  `open` ones in the whole module, and through an `import` (see "Imports").
- The kinds of leaf: class, struct, actor and type alias are class (as a C# and a Rust struct), protocol interface, enum
  enum, function and macro function, `let` and `var` variable.
- Two declarations of one path in one file, as in the branches of an `#if`, are one declaration; every branch of an
  `#if` is read (go.md decision 3).
- Top-level code that declares nothing, as in `main.swift`, is the script leaf `<file>_script` of its file (decision 7).

## Extensions

An extension adds members, nested types and conformances to the type it names (decision 2):

1. In a file that declares the extended type, its uses are uses of the type.
2. In any other file, the extension of a project type is the implementation part of the type: a leaf with the type's
   path in that file, whose uses are the extension's uses, and which uses the type, as a Rust `impl` in another file
   (rust.md decision 3).
3. The extension of a type the project does not declare (`extension String`, `extension Array where Element == Creature`)
   is a declaration of its own, of the kind class, named after the type as written, as a Dart extension on a library type
   (dart.md); extensions of one such type in one module are copies of one path. A type it nests, `String.Style`, is
   found by its qualified name and by its simple name inside the extensions of that type, in the own module and in an
   imported one; a use of the library type itself draws no edge (decision 8).

A use of a type means its declaration, never its implementation parts. A member that an extension of a project type
adds is called on a value whose type the parser does not infer, so the call draws no edge (decision 2).

A member that an extension of a library type adds is found by its name (decision 9): a name written after a dot or in
a key path, `title.shouted()`, `.d20` or `\.glow`, is a use of every extension of a library type that adds a member of
that name, in the own module and in each module the file imports whole, a `private` or `fileprivate` extension only from
its own file. The use points at the file of each such extension, also from another extension of the same library type.
`self.glow` in a project type that declares `glow` itself, in an extension or in a project supertype means that member,
as rule 2 of a simple name, and draws no edge.

## Imports

- `import M`, `@testable import M`, `@_implementationOnly import M` and `internal`/`public import M` make the top-level
  declarations of the project module `M` visible in the file; the attributes and access levels change nothing here.
- `import struct M.N` (and `class`, `enum`, `protocol`, `typealias`, `func`, `let`, `var`) makes only `M.N` visible
  through that import.
- `@_exported import M` passes `M` on: a file that imports the re-exporting module sees `M`'s declarations too, and a
  name through it means the declaration in `M`, as a Rust re-export of a module declares nothing (decision 6).
- An import of a module the project does not declare (`Foundation`, `SwiftUI`, `Logging`) makes nothing visible.

An import draws no edge of its own; an edge comes from a use of a name.

## A simple name `N`

Looked up in this order; the first place that binds `N` wins:

1. The declaration it is written in: a generic parameter of the enclosing type or function; a parameter of the
   function, initializer, subscript or closure; a local of the block it is declared in; the variable of an `if let`,
   `while let` or `if case` in its branch, of a `guard let` in the rest of its block, of a `for` in the loop, of a
   `case let` in its case, `error` and the variables of a `catch` in its block; `self`, `Self` and `super`. Such a name
   draws no edge (decision 3).
2. A member of the type it is written in, then of each enclosing type outwards: the members and nested types the type,
   its extensions anywhere in the project and its project supertypes declare. A nested type is a use of that nested
   type; any other member draws no edge.
3. A top-level declaration of the own module, in any file; a `private` or `fileprivate` one only from its own file,
   which there comes before another file's declaration of the name.
4. A top-level declaration of a module the file imports. A name several imported modules declare means each of them
   (dart.md rule 3).
5. None of these: no edge; the standard library, Foundation and other library names end here.

## A qualified name `A.N`

- If `A` resolves as a type by the simple-name rules, `A.N` is the nested type `N` of it (`DTO.Creature`), declared in
  the type or in any of its extensions. If no nested type `N` exists, `N` is a member (`HitPoints.full`,
  `CreatureType.dragon`, `Creature.self`, `Creature.Type`) and `A.N` is a use of `A`.
- Otherwise, if `A` is the name of a project module, `A.N` is exactly the top-level declaration `N` of it
  (`CellarsAndCentaurs.Speed`). A type named like a module hides the module, as in Swift.
- Otherwise `A` is a value, a library type or a library module: no edge (decision 3).
- The qualifying type is no dependency of its own: `DTO.Creature` depends on `DTO.Creature` only.
- A member written without a type (`.flying`, `.init(…)`) has its type inferred by the compiler: no edge.
- Whatever a name after a dot is written on, it is also a member use of the extensions of library types (decision 9).

## Kinds of use

A type in the inheritance clause of a class, struct, enum, actor or extension (`class Centaur: Creature, Wanderer`) is
used as `inheritance`; when it names a project protocol, the kind is `implementation`. The syntax cannot tell a base
class from a protocol, so the kind follows from the declaration the name resolves to (csharp.md). A protocol in the
inheritance clause of a protocol is `inheritance`. Every other use is `usage`: types in signatures and bodies, generic
arguments and constraints, `is`, `as`, `as?`, key paths, metatypes, `some` and `any`, calls of top-level functions,
reads of top-level variables, an attribute (`@NonNegative`, `@Rolled(sides: 20)`, a result builder, a global actor, an
attached macro) and a freestanding macro (`#name(…)`), each looked up by the simple-name rules (decision 4).

## Tests

A file in a test folder (`Tests/`), as the scanner tells test files, counts only with `--include-tests`.

## Probes

Each rule is tested by a probe under `sample-projects/regression/swift/`.

| Rule | Probe | Today |
| --- | --- | --- |
| Modules 1 and 2: a target's folder from `path:` or `Sources/<name>`, its module without an import | `spec-package-targets` | ok |
| Modules 1: the module name is the target name with `-` written `_` | `spec-module-name` | ok |
| Modules 1, tests: a test target in `Tests/<name>` imports the tested module | `spec-test-target` | ok |
| Modules 2: without a `Package.swift` all files are one module | `spec-no-package` | ok |
| Modules 2, decision 1: without a target, test code is a module that sees the root module and that it does not see | `spec-tests-without-package` | ok |
| Modules 2: another module's declaration is not visible without an import | `spec-module-boundary` | ok |
| Modules 3, decision 5: `Package.swift` declares nothing and draws no edge | `spec-manifest` | ok |
| Declarations, decision 4: a top-level function and variable | `spec-top-level-function` | ok |
| Declarations: a `private` or `fileprivate` top-level declaration | `spec-private-top-level` | ok |
| Declarations: a nested type, `DTO.Creature` | `spec-nested-type` | ok |
| Declarations: a type nested in an extension in another file | `spec-nested-in-extension` | ok |
| Declarations: a type declared in a function body | `spec-local-type` | ok |
| Declarations: a type alias | `spec-typealias` | ok |
| Declarations: the branches of an `#if` | `spec-conditional-compilation` | ok |
| Declarations, decision 7: top-level code | `spec-top-level-code` | ok |
| Extensions 1: an extension in the type's own file | `spec-extension-same-file` | ok |
| Extensions 2, decision 2: an implementation part | `spec-extension-part` | ok |
| Extensions 2: a conformance an extension adds | `spec-extension-conformance` | ok |
| Extensions 3: an extension of a library type | `spec-extension-library-type` | ok |
| Extensions 3, decision 8: a type nested in an extension of a library type | `spec-library-extension-nested-type` | ok |
| Extensions, decision 2: a member an extension adds, called on a value | `spec-extension-member-call` | ok |
| Extensions, decision 9: a member an extension of a library type adds, after a dot or in a key path | `spec-library-extension-member` | ok |
| Extensions, decision 9: such a member of another module, through its import | `spec-library-extension-member-import` | ok |
| Imports: `import M` | `spec-import-module` | ok |
| Imports: an import counts for its own file | `spec-import-per-file` | ok |
| Imports: `import struct M.N` | `spec-scoped-import` | ok |
| Imports, decision 6: `@_exported import M` | `spec-exported-import` | ok |
| Imports: an import alone draws no edge | `spec-unused-import` | ok |
| Simple name 1, decision 3: a parameter, local or closure parameter | `spec-local-binding` | ok |
| Simple name 1, decision 3: a local in its block, `if let` in its branch, `guard let` after it | `spec-block-scope` | ok |
| Simple name 1: the variables of `for`, `case let` and `catch` | `spec-pattern-variable` | ok |
| Simple name 1: a generic parameter | `spec-generic-parameter` | ok |
| Simple name 2: a member or nested type before a top-level declaration | `spec-member-over-module` | ok |
| Simple name 2: a nested type of a project superclass | `spec-inherited-nested-type` | ok |
| Simple name 2: a nested type an extension in another file adds | `spec-extension-nested-type` | ok |
| Simple name 3 and 4: the own module before an imported one | `spec-own-over-import` | ok |
| Simple name 4: a name two imported modules declare | `spec-import-ambiguous` | ok |
| Simple name 5: a library module, the own module first | `spec-library-import` | ok |
| Qualified name: a module-qualified name | `spec-module-qualified` | ok |
| Qualified name: a type named like a module hides it | `spec-type-shadows-module` | ok |
| Qualified name: a static member, an enum case, `.self`, `.Type` | `spec-static-member` | ok |
| Qualified name, decision 3: a member without its type, a member of a value | `spec-implicit-member` | ok |
| Kinds of use: superclass, protocol, protocol of a protocol | `spec-inheritance` | ok |
| Kinds of use, decision 4: property wrapper, result builder, global actor, macros | `spec-attributes` | ok |
| Kinds of use: generic arguments, sugar, casts, key paths, `some`, `any`, typed throws | `spec-type-positions` | ok |

## Not supported

- The type of an expression is not inferred: a method or property called on a value, and a member an extension of a
  project type adds, draws no edge, and a member written without a type (`.flying`) neither. A member an extension of a
  library type adds is matched by its name alone, so a name the receiver's own type declares too points at the
  extension as well (decision 9).
- A member of an extension of a library type called without a dot inside another extension of that type (`shouted()`
  for `self.shouted()`) draws no edge.
- A member that a library supertype declares (`NSObject.description`) is not known, so the same name of a project
  top-level declaration means that declaration (rule 2 of a simple name finds no member).
- Xcode projects are not read: without a `Package.swift`, all files of the analysis root form one module, the files
  below a `Tests` folder its test module.
- `sources:` and `exclude:` of a target are not read; a file below a target's folder belongs to it.
- Overloads of one function name in several files of a module: each file declares a copy, and the copy rule picks one.
- Objective-C seen from Swift and the other way round (bridging headers, `@objc` names) is not resolved.
- Code a macro or a build plugin generates is not analysed.
- Where tree-sitter-swift cannot parse a type, as a freestanding macro with a trailing closure in a type body, the
  members after the error are read as top-level declarations and code of the file: their uses stay in the file, on the
  wrong leaf.

## Decisions

1. A module is a target of a `Package.swift`; a file no target holds belongs to one module named after the analysis
   root. Xcode projects are not read (Christian, 2026-12-15). Test code no target holds is a module of its own that
   sees that module and that no module sees, as an Xcode test target is: a stub a test declares in place of a library
   type never stands for that type in the tested code (Christian, 2026-12-16).
2. An extension in another file than its type is an implementation part, as a Rust `impl` (rust.md decision 3): it uses
   the type, a use of the type means the declaration only, and a member an extension adds draws no edge when called
   (Christian, 2026-12-15, over a use of the type meaning every part as a C# partial class, and over matching extension
   members by name as in dart.md decision 4).
3. A name binds where Swift scopes it, as in dart.md decision 1, and a local name, a member of a value and a member
   written without its type draw no edge, as in rust.md decision 10 (derived 2026-12-15).
4. A use is every name the compiler resolves, in signatures and bodies, including calls of top-level functions, reads of
   top-level variables, attributes and macros, as rust.md decision 4 (derived 2026-12-15).
5. `Package.swift` declares nothing and draws no edge: SwiftPM compiles it alone against `PackageDescription`, and no
   module of the project can name what it declares (derived 2026-12-15).
6. `@_exported import M` declares nothing and passes `M`'s names on, as a Rust re-export of a module (rust.md
   decision 7); a whole module is re-exported, never single names (derived 2026-12-15).
7. Top-level code is a script leaf `<file>_script`, also in a file with declarations, as php.md decision 8 and
   typescript.md decision 3 (derived 2026-12-15).
8. A type nested in an extension of a library type is found as a nested type of a project type is, while the library
   type itself, which the project does not declare, draws no edge: the nested type is the project's, and server and
   UI code nest their own types in library types such as `HTTPFields` or `EnvironmentValues` (derived 2026-12-15).
9. A name written after a dot or in a key path is a use of every extension of a library type in scope that adds a member
   of that name, as dart.md decision 4, while decision 2 stays for extensions of project types: SwiftUI code reaches its
   modifiers, styles and environment values only through such extensions (`.cardStyle()`, `.toggleStyle(.tavern)`,
   `\.glow`), and a member name the project adds to a library type is rarely one the library declares too
   (Christian, 2026-12-16).
