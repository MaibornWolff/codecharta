# Dependencies Feature

## Overview

The dependencies feature extracts structural dependency information from source files: package declarations, imports, class/interface/enum declarations, and the types each declaration uses. This data is consumed by DependaCharta (DC) to build dependency graphs, detect cycles, and assign architectural levels.

Java, Kotlin, C#, C++, TypeScript, JavaScript, Go, Python, PHP, Vue, Delphi, Rust, Angular templates, and SQL are implemented.

## Architecture

Follows the vertical slice pattern used by metrics and extraction, but without a port/adapter layer since no transformation is needed between the domain mapping and the collector:

```text
API                          Integration                    Languages
┌──────────────────────┐     ┌────────────────────────┐     ┌──────────────────────────┐
│ TreeSitterDependencies│────>│ DependenciesFacade     │     │ languages/java/          │
│   .analyze()         │     │   ↓                    │     │   JavaDependencyMapping   │
│                      │     │ DependencyCollector     │     │   extractors/            │
│ Validates language   │     │   calls lambdas from   │     │     PackageExtractor      │
│ support, delegates   │     │   LanguageDependency-  │<────│     ImportExtractor       │
│ to facade            │     │   Mapping directly     │     │     DeclarationExtractor  │
└──────────────────────┘     └────────────────────────┘     │     UsedTypeExtractor     │
                                                            └──────────────────────────┘
```

### Data flow

```text
Source code string
  → TreeSitterDependencies.analyze(code, Language.JAVA)
    → DependenciesFacade applies preprocessor, passes mapping to collector
      → DependencyCollector parses with the FFM binding (FfmSyntaxTree.parse)
        → LanguageDependencyMapping lambdas called:
          1. extractPackagePath()  → ["com", "example", "service"]
          2. extractImports()      → [ImportDeclaration(path, isWildcard, namespacePath, kind)]
          3. extractDeclarations() → [Declaration(name, type, usedTypes)]
  → DependencyResult
```

### Key files

| File | Purpose |
|---|---|
| `api/TreeSitterDependencies.kt` | Public API — validates language support, delegates to facade |
| `integration/dependencies/DependenciesFacade.kt` | Entry point — applies preprocessor, passes mapping to collector |
| `integration/dependencies/DependencyCollector.kt` | Parses AST, calls mapping lambdas, assembles result |
| `shared/domain/DependencyMapping.kt` | `LanguageDependencyMapping` data class + `DependencyMapping` wrapper |
| `shared/domain/DependencyResult.kt` | Result types: `DependencyResult`, `Declaration`, `ImportDeclaration`, `UsedType` |

## Domain model

```kotlin
data class DependencyResult(
    val packagePath: List<String>,          // ["com", "example", "service"]
    val imports: List<ImportDeclaration>,
    val declarations: List<Declaration>,
    val embedded: List<EmbeddedDeclarations> = [] // what the embedded sources of declarations declare, see below
)

data class ImportDeclaration(
    val path: List<String>,                 // ["java", "util", "List"]
    val isWildcard: Boolean,                // true for "import java.util.*"
    val namespacePath: List<String> = [],   // namespace scope: [] = global, ["My", "Namespace"] = scoped to that namespace
    val kind: ImportKind = STANDARD         // see "Import kinds"
)

enum class ImportKind {
    STANDARD,  // e.g., Java `import`, Kotlin `import`, C# `using`, C++ `using namespace`/`using X::Y`
    INCLUDE,   // C++ `#include` — the adapter resolves the path
    REEXPORT,  // Rust `pub use`
    MEMBER     // Python `from module import name` — the last path segment is the imported name
}

data class Declaration(
    val name: String,                       // "MyService"
    val type: DeclarationType,              // CLASS, INTERFACE, ENUM, RECORD, ANNOTATION, FUNCTION, VARIABLE, REEXPORT, SCRIPT
    val usedTypes: Set<UsedType>,           // types referenced inside this declaration
    val parentPath: List<String> = [],      // namespace/package path: ["com", "example"]
    val angular: AngularDeclaration? = null, // what an Angular decorator declares: selectors, pipeName, templateUrl, imports, ...
    val isFileScoped: Boolean = false       // only its own file can name it: Kotlin `private` top level, a C# `file` type
)

data class UsedType(
    val name: String,                       // "List"
    val genericTypes: List<UsedType> = [],  // [UsedType("String")] for List<String>
    val namespacePrefix: List<String> = [], // ["A", "B"] for A::B::Settings; [] for unqualified
    val usage: TypeUsage = USAGE,           // how the declaration uses the type; only PHP tells the ways apart
    val alternativeName: String? = null,    // "ObsoleteAttribute" for the C# attribute [Obsolete]; null elsewhere
    val fallbacks: List<UsedType> = []      // what the use means, in order, when it names nothing; Python and PHP
)
```

### Import kinds

`ImportDeclaration.kind` distinguishes imports that share the same shape but require different downstream handling:

| Kind | Source | Adapter handling |
|---|---|---|
| `STANDARD` (default) | Java `import`, Kotlin `import`, C# `using`, C++ `using namespace` / `using X::Y`, Rust `use` | Consumed as-is — the `path` is already the canonical reference |
| `INCLUDE` | C++ `#include "…"` or `#include <…>` | The adapter reads the include lines of the files itself (`CppIncludes`), as its include rules need `"…"` apart from `<…>`, which this triple drops. A PHP `require` or `include` is no import but a use, see "Namespace-prefix handling" |
| `REEXPORT` | Rust `pub use module::Type` (incl. `pub(crate) use`) in `analyze()` | DC's legacy adapter models it as a forwarding node. The dependency parser reads Rust through `rustModule()` instead, see "Rust module facts" |
| `MEMBER` | Python `from module import name` and `from module import *` | The last path segment is the imported name (none for a wildcard). A relative module starts with one `.` segment per leading dot, which the adapter resolves against the module path of the file. The adapter makes the names a package's `__init__.py` imports re-export leaves; the uses of a declaration need no import, as the extractor reports each with the module it binds |

Without the `INCLUDE` tag, a C++ DC adapter cannot tell `#include "foo"` (needs path normalization) from `using foo;` (must not be normalized) — both produce the same `(path, isWildcard, namespacePath)` triple. TSE extractors tag the AST source; adapters branch on `kind`.

Java, Kotlin, C#, TypeScript, JavaScript, Go, PHP, Delphi and Vue leave the field at its default (`STANDARD`).

### Namespace-prefix handling

`UsedType.namespacePrefix` captures the scope segments that appear *before* a type name at the use site. For `A::B::Settings` it is `["A", "B"]`; for an unqualified `Settings` it is `[]`.

**Why it exists — and why it's essentially a C++ concern:**

| Language | Typical style | Does `namespacePrefix` carry info? |
|---|---|---|
| Java, Kotlin, C# | Import types at the top, use short names inline. Qualified inline usage (`com.other.Settings s`) is rare and idiomatically discouraged. | No — always empty. The import list already carries the neighborhood info the resolver needs. |
| C++ | `using namespace` is discouraged in headers because it pollutes scope. Writing `cppcheck::Settings` inline is **the normal way** to reference cross-namespace types. | Yes — populated on every qualified reference, in a type or an expression (`SpeedType::WALKING`); a leading `::` is the first segment `::`. |
| Go | Import-aliased usage (`pkg.Type`) is idiomatic but stored as a dotted string in `UsedType.name`; the resolver splits on `.`. | No — always empty. |
| TypeScript, JavaScript, Vue | A name means the binding the compiler sees: a local one hides it, else an import or a declaration of the module, else a global. | Only as a marker — the extractor leaves out what a local binding hides and reports a name through a module binding as that binding plus the members read behind it (`ns.Shapes.Circle`, `dynamic_import_<offset>.A`), a renamed import under its local name. The prefix is `GLOBAL` for a name no module binding binds, `COMPONENT_TAG` for a tag of a Vue template, and the specifier for a side-effect import (name `MODULE_SCRIPT`) and for `export { default as B } from` (name `DEFAULT_EXPORT`). |
| Python | A name means whatever binds it where it is used: a declaration of the module, an import, a wildcard import. | Yes — the extractor finds the binding Python sees for each name and reports the use with the module the name is looked up in as prefix (empty for the own module, one `.` per leading dot for a relative import, a last `*` for a wildcard import) and the name with the attribute names behind it as `name` (`Order.Line`); `fallbacks` hold what the use means when a wildcard import does not bind the name. |
| PHP | Names are resolved per file, through the `use` imports of the namespace block, the current namespace, `namespace\` and fully qualified names. | Yes — the extractor resolves every name as the compiler does and reports it as its namespace plus its name; a function or constant PHP may look up globally carries the global name in `fallbacks`. An include is a use named `MODULE_SCRIPT` with the path it names as prefix, relative to the including file, a first empty segment for an absolute path. |
| Rust | A `use` brings most types into scope, but fully-qualified inline references (`crate::a::Foo`, `super::B`) without a `use` are legal and common. | In `analyze()`, populated for `scoped_type_identifier` references (the scope segments before the final name, verbatim incl. `crate`/`self`/`super`). `rustModule()` writes each path whole, see "Rust module facts". |

**How an adapter consumes it:** the C++ adapter looks the written name, prefix included, up as the compiler does
(`docs/name-resolution/cpp.md` of the dependency parser). DC's legacy adapters instead, when building a node's `dependencies` set, emit a synthetic `Dependency(Path(namespacePrefix), isWildcard = true)` per `UsedType` that has a non-empty prefix. This mirrors what DC's legacy C++ analyzer did implicitly via `TypeExtractionService.extractTypeWithFoundNamespacesAsDependencies`: for every qualified usage, add a wildcard pointing at the type's neighborhood so the resolver can match the short name against classes declared there.

The resolver itself needs no changes — the existing wildcard-matching loop in `Node.resolveTypeImport` already prepends wildcards to type names and looks for project matches.

### Usage of a type

`UsedType.usage` says how a declaration uses a type: `INHERITANCE`, `IMPLEMENTATION`, `CONSTANT_ACCESS`,
`RETURN_VALUE`, `INSTANTIATION`, `ARGUMENT`, or `USAGE` for any other way. The PHP extractor fills every kind (a function call, a constant read, a trait, an attribute or an include is `USAGE`, a constant read `CONSTANT_ACCESS`); Java,
Kotlin and C# report `INHERITANCE` and `IMPLEMENTATION`, C++ `INHERITANCE`; every other use stays `USAGE`. Two used types that differ only in `usage` are two entries of the set. DC
identifies a type by its name alone, so its adapter keeps the first: the order of the set decides which usage a
dependency gets.

### Declarations without a name of their own

- `DeclarationType.SCRIPT` (PHP): the top-level code of a file, every statement outside the declarations, `namespace`,
  `use`, `declare` and `define` calls, is one declaration with an empty name next to the file's declarations, which
  carries what that code uses; a file without such code has none. The adapter names it `<file>.script` at the file's
  path.
- `DeclarationType.SCRIPT` (SQL): the statements outside any `CREATE` of a file, such as an `INSERT … SELECT` of a
  migration, are one declaration with an empty name next to the objects the file creates.
- A Vue component is one `CLASS` named `DEFAULT_EXPORT`, like the default export of a JavaScript file. Its used types
  are the components its template names. The adapter names it after the file.
- An Angular template is one `SCRIPT` with an empty name. Its used types are the names of the pipes it uses; its
  elements, each with its tag, attributes, bindings and classes, are `AngularDeclaration.elements`, which the adapter
  matches against the selectors of the project's components and directives.

### Marked C and C++ declarations

C and C++ mark a declaration that is no class body by its first parent path segment, followed by its namespaces and
classes:

- `FORWARD_DECLARATION`: a forward declaration (`class Creature;`), also the tag of `typedef struct Stable Stable;`
  and the class of an unqualified `friend class Util;`, in the namespace around it. It declares no leaf but makes the
  name visible.
- `ALIAS`: a type alias, `using Entity = CreatureEntity;` or a `typedef` of another name, whose used type is the type
  it names. A `typedef` a macro keeps the parser from reading is none.
- `IMPLEMENTATION`: the member functions a file defines for a class whose body lies in another file, and the explicit
  or partial specializations of a template, under the class's or template's name.

A class tag without a body in a type (`struct Roost *held;`) is a used type whose `fallbacks` hold the path of the
declaration it makes when no visible declaration has its name, written from `::`. A name a template parameter, or a
class or alias declared earlier in the function body, means is no used type; a class or alias declared in a function
is no declaration.

### Selectors and pipe names

An Angular template refers to a component or directive by an element its selector matches (`<app-cave-map>`,
`<div appHighlight>`) and to a pipe by its pipe name (`| goldCoins`), not by the class name. The TypeScript extractor
reads them off the `@Component`, `@Directive` and `@Pipe` decorators: `AngularDeclaration.selectors` holds each
alternative of a selector list (`AngularSelectorParser`: tag, attributes with values, classes, `:not(…)` parts),
`pipeName` the pipe name. A template's elements are read the same way (`TemplateElements`), a structural directive
as an `ng-template` element of its own (`StructuralDirectives`); the adapter matches them as Angular's
`SelectorMatcher` does.

### Embedded sources

A file can hold sources in another language: a Vue component its script blocks, an Angular component in TypeScript
its inline template. An `EmbeddedSourceMapping` finds them as `EmbeddedSource(content, language, owner)`: the one of
`LanguageDependencyMapping.embeddedSources`, or else the one of `LanguageDefinition.embeddedSources`. TypeScript
registers its inline templates once, in the definition, so they count for metrics and text extraction as well; Vue
registers its script blocks in the dependency mapping only, as its metrics and text extraction read the script through
a preprocessor. `DependenciesFacade` analyses each source in its own language:

- A source without an owner, such as a script block, belongs to the file: its imports are appended to the imports of
  the file, and what it declares is dropped.
- A source with an owner, such as an inline template, belongs to the declaration of that name: what it declares becomes
  an `EmbeddedDeclarations(owner, language, declarations)` of `DependencyResult.embedded`. The adapter makes the
  template a node of its own inside the component, `<Component>.template`.

Metrics and text extraction parse only the script of a Vue file, with the JavaScript grammar and a preprocessor that
cuts the script out. Dependency extraction needs the template as well, so `VueDependencyMapping` sets
`grammarOfWholeFile` to the Vue grammar: the whole, unprocessed file is then parsed with it.

### Rust module facts

`TreeSitterDependencies.rustModule(content)` returns a `RustModule` (types in `languages/rust/model`), what the Rust
name lookup of the dependency parser (`docs/name-resolution/rust.md`) needs from one file; the parser reads Rust only
through it, `analyze()` stays for other consumers. Every fact carries the chain of inline modules it stands in
(`inlinePath`) and whether `#[cfg(test)]` marks it, on itself or on an inline module around it:

- `modDeclarations`: `mod m;` and `mod m { … }`, with `#[path]` and `#[macro_use]`.
- `items`: structs (a tuple or unit struct also in the value namespace), enums with their variants, unions, traits,
  type aliases, functions, consts, statics, `macro_rules!` (with `#[macro_export]`), with their visibility and the
  `paths` they write.
- `uses`: one entry per name a `use` binds (`binding` null for a glob or `as _`), `self` in a group naming the group's
  path, a leading `::` as an empty first segment.
- `impls`: the base path of the type and of the trait an `impl` names, and the `paths` it writes.
- `externCrates`: `extern crate x as y;`.

A `RustPath` is a path as written, in the namespace the compiler looks it up in: `TYPE` for a type position, `VALUE`
for an expression or pattern, `MACRO` for `m!`, `ANY` for the tokens of a macro's arguments, which tree-sitter does not
parse and which are read as the expressions they almost always are. Signature and body count alike; what a generic
parameter, a local variable, a pattern or an item of an enclosing block binds is left out, a name a block `use` imports
is written as its path, and the globs of enclosing blocks come along as `blockGlobs`. A field or method on a value is no
path, nor is the body of a `macro_rules!`. A lower-case identifier pattern binds a name, an upper-case one is a path.

### Dart file facts

`TreeSitterDependencies.dartFile(content)` returns a `DartFile` (types in `languages/dart/model`), what the Dart name
lookup of the dependency parser (`docs/name-resolution/dart.md`) needs from one file; Dart has no `analyze()` mapping:

- `directives`: `library`, `import`, `export`, `part` and `part of`, each with its URIs (a conditional import's
  configurations after the first), its prefix, its `show` and `hide` names, or the dotted name of a library.
- `declarations`: the top-level classes, mixins, enums, extensions, typedefs, functions and variables (a getter or
  setter is a function), each with the names it uses as written (`model.Creature` with the qualifier `model`), those it
  binds itself left out, how it uses them (`extends`, `with` and a mixin's `on` as inheritance, `implements` as
  implementation), and the member names it writes after a dot. An extension also has the members it adds; an unnamed
  one is named `extension on <Type>`.

### Swift file facts

`TreeSitterDependencies.swiftFile(content)` returns a `SwiftFile` (types in `languages/swift/model`), what the Swift name
lookup of the dependency parser (`docs/name-resolution/swift.md`) needs from one file; Swift has no `analyze()` mapping:

- `imports`: the module of each `import`, the one name a scoped import (`import struct M.N`) lets through, and whether
  `@_exported` passes the module on.
- `declarations`: the top-level classes, structs, actors, enums, protocols, type aliases, functions, macros, variables
  (one per name a `let` or `var` binds) and extensions, the branches of an `#if` alike, each with whether it is
  `private` or `fileprivate`, the type an extension extends as written, the names of its members and enum cases, its
  nested types as declarations of their own, and the names it uses as written (`DTO.Creature`, `Dice.roll`), the
  inheritance clause as inheritance. A name bound where Swift scopes it (parameter, generic parameter, local, closure
  parameter, `if let`, `guard let` for the rest of its block, `for`, `case let`, `catch`), a member after a dot on a
  value and a member written without its type (`.flying`) are left out; attributes and macros are uses.
- `script`: the names the top-level code of the file uses, null without such code.

### Delphi unit facts

`TreeSitterDependencies.delphiUnit(content)` returns a `DelphiUnit` (types in `languages/delphi/model`), what the
Delphi name lookup of the dependency parser (`docs/name-resolution/delphi.md`) needs from one file; the parser reads
Delphi only through it, `analyze()` stays for other consumers:

- the kind (unit, program, library), the unit name as its segments, and the interface and implementation `uses`; a
  program's or library's single `uses` counts as its implementation `uses`.
- `declarations`: every type (class, record, interface, helper, enum, any other type), free routine, constant and
  variable, with its section, the outer types of a member type, its members, base types and generic parameters.
- `names` per declaration and in `script` (a program's main block, a unit's `initialization` and `finalization`): each
  name as written, up to the first call or index, with the section it stands in and the type whose members it sees
  first. A method body counts for its type; what a routine declares inside itself (parameters, `Result`, `Self`, local
  constants, variables, types and routines, inline and loop variables) is left out, ignoring case as the compiler does.
  An attribute is marked, so `[Table]` can mean `TableAttribute`.

### VBA module facts

`TreeSitterDependencies.vbaModule(content, language)` returns a `VbaModule` (types in `languages/vba/model`) for a
VBA module or class (`Language.VBA`) or a VB6 form (`Language.VB6`), what the VBA name lookup of the dependency parser
(`docs/name-resolution/vba.md`) needs from one file. VBA has no `analyze()` mapping:

- the module name from its `VB_Name` attribute (empty without one), and whether it is a class: an exported class,
  form, report or document module and a VB6 form start with a `VERSION` line, a standard module does not.
- `declarations`: every routine (`Sub`, `Function`, the accessors of a property as one, `Declare`), each variable and
  constant of a module-level `Dim`, `Private`, `Public`, `Global` or `Const` line, every `Type` with its fields and
  `Enum` with its values, with whether other modules see it. Every branch of an `#If` counts.
- `names` per declaration and of the module (`Implements`, event parameters): each name as written, up to the first
  call or bang; what a routine declares (parameters, `Dim`, `Static`, `Const`) and `Me` are left out, ignoring case as
  the compiler does, and so are labels, `With` members and the conditions of an `#If`. A form or report a literal
  names (`DoCmd.OpenForm "x"`, `FormName:="x"`, `DoCmd.OpenReport`, `Forms!x`, `Forms("x")`, `Reports!x`,
  `Reports("x")`, `CurrentProject.AllForms("x")`, `AllReports("x")`) comes as a name of kind `FORM` or `REPORT`, a query
or table (`DoCmd.OpenQuery "x"`, `OpenRecordset("x")`, `QueryDefs("x")`, `DLookup("Field", "x")` and the other domain
functions, a `RowSource` or `RecordSource` set to `"x"`) of kind `RELATION`; a `DoCmd` method with an object type
(`DoCmd.Close acForm, "x"`) by that type. A literal that holds SQL names none.

### Access query facts

`TreeSitterDependencies.accessQuery(content)` returns an `AccessQuery` (in `languages/sql/model`) for the SQL text of
one Access query, read with the SQL grammar: its `names` as `sqlScript()` reads those of a statement, and the `forms`
and `reports` that a bang chain names (`[Forms]![frmOrders]![txtId]` names `frmOrders`), whose links are no names.

### SQL script facts

`TreeSitterDependencies.sqlScript(content)` returns a `SqlScript` (types in `languages/sql/model`), what the SQL name
lookup of the dependency parser (`docs/name-resolution/sql.md`) needs from one file; the parser reads SQL only through
it, `analyze()` stays for other consumers:

- `objects`: every table, view, synonym, sequence, type, domain, routine, trigger, package specification, package body
  and object type body a statement creates, with its name as written (without a database in front of the schema) and
  the default schema `SET search_path`, `SET SCHEMA` or `ALTER SESSION SET CURRENT_SCHEMA` set before it; `ALTER`,
  `CREATE INDEX … ON` and `COMMENT ON` as a change of the object they name. The grammar leaves sequences, types,
  domains, changes and schema settings as plain tokens, which the readers spell out.
- `members` of a package or object type body: its routines, and the constants, variables, types, cursors and
  exceptions a package declares.
- `names` per object, member and in `statements` (the statements outside every object, grouped by default schema):
  each name in its comparable parts with the kind of object its position asks for, relation, routine, type, sequence,
  a possible package member (`pricing.c_max`, or a plain identifier inside a package) or, for what a synonym stands
  for, any. What a local hides is left out: parameters, variables, cursors, nested routines, loop variables, common
  table expressions, temporary tables a routine creates and the rows a trigger sees.

### Bundler aliases

`TreeSitterDependencies.bundlerAliases(configuration)` reads `resolve.alias` of a webpack, vite or vue-cli
configuration. An alias is a name, the path parts and where the path starts (`AS_WRITTEN`, `CONFIG_DIRECTORY`,
`WORKING_DIRECTORY`); the adapter joins the parts on the file system.

### Primitive and sized-type representation

For languages with built-in primitive types (currently C++; relevant whenever a new language adds support), TSE emits the trimmed source text of the AST node verbatim — no semantic normalization.

| AST shape | Emitted `UsedType.name` |
|---|---|
| `void`, `int`, `bool`, `char`, `double`, `size_t`, `int64_t`, … (`primitive_type`) | `"void"`, `"int"`, `"bool"`, … (the literal source token) |
| `unsigned int`, `signed long` (`sized_type_specifier` with primitive child) | `"unsigned int"`, `"signed long"` (the full source span) |
| Bare `unsigned`, bare `signed` (`sized_type_specifier` without primitive child) | `"unsigned"`, `"signed"` |

**What TSE does not do:** the DC-legacy C++ analyzer normalized bare `unsigned` and `signed` to `"int"` (the C standard's implicit type). TSE deliberately doesn't replicate that — semantic normalization is a language-quirk concern that doesn't belong in a generic AST extractor, and the resolver doesn't need it (no project class is named `int`/`unsigned` so primitives don't produce dependency edges anyway).

**Resolver impact:** primitives don't resolve to project nodes in any realistic codebase, so they're effectively invisible at the `.cg.json` layer. They do appear in `usedTypes` though, which means test assertions over `usedTypes` need to account for them — write `containsExactlyInAnyOrder(...)` with the primitive included, or filter the collection before asserting if the test only cares about user-defined types.

### Generic types representation

`UsedType` stores generic type arguments **nested only** inside the parameterized type, never duplicated as standalone entries. For `List<String>` an extractor produces a single entry:

```kotlin
UsedType(name = "List", genericTypes = listOf(UsedType(name = "String")))
```

— not two parallel entries (`List` plus a flat `String`). The same rule applies recursively: `Map<Key, Container<Item>>` is one nested tree; the inner `Key`, `Container`, and `Item` do not appear as standalone `UsedType`s in the set.

**Why this differs from DC legacy:** some DC legacy analyzers (notably C++) emitted both forms — the wrapped type **and** flat duplicates of its generic arguments — so their `usedTypes` sets were larger and had redundant entries. TSE represents the AST shape directly.

**Why it's not a behavioral regression:** when DC's pipeline turns `usedTypes` into `Dependency` edges, `Node.resolveTypes` walks each `Type` via `Type.containedTypes()`, which recursively descends into `genericTypes` and treats every contained name as a candidate for resolution. The dependency graph is computed from the flattened view; the storage shape is just the AST one. So `List[String]` still resolves to a dep on a project class `String` (if one exists) — flattening is deferred from extract-time to resolve-time.

**What this means for adapters and tests:**

- DC adapters: nothing to do — the existing `Node.resolveTypes` flattening handles both shapes transparently. Don't add a pre-flattening pass; it would create duplicate edges.
- Test assertions: when checking `usedTypes` in a TSE-backed analyzer test, write the assertion against the nested shape (`Type.generic("List", listOf(Type.simple("String")))`), not against flat-duplicate expectations carried over from DC legacy.


## Adding a new language

### 1. Create the dependency mapping

```kotlin
// languages/newlang/NewLangDependencyMapping.kt
object NewLangDependencyMapping {
    val dependencyMapping = LanguageDependencyMapping(
        extractPackagePath = PackageExtractor::extract,
        extractImports = ImportExtractor::extract,
        extractDeclarations = DeclarationExtractor::extract
    )
}
```

### 2. Create extractors in `languages/newlang/extractors/`

Each extractor is an `internal object` with an `extract` function. Use direct tree traversal (`TreeTraversal.findAllDescendantsOfType`, `findAllDescendantsGroupedByType`, etc.) — not TSQuery.

Two rules follow from how nodes are stored:

- **Never keep a `SyntaxNode` beyond the `extract` call that received the root**, in a field, a cache or the result. Its memory is reused afterwards, and a kept node then reads as another node without any error. Return names and paths, not nodes.
- **Do not search the whole tree once per declaration.** Every node reached during one `extract` call stays in memory until it returns, so such a search costs memory as well as time: a generated C# file once needed 6.7 GiB that way. Search once and reuse the result.

Required extractors:
- **PackageExtractor** — extracts the package/module path as `List<String>`
- **ImportExtractor** — extracts imports as `List<ImportDeclaration>`
- **DeclarationExtractor** — finds class/interface/enum declarations, delegates to UsedTypeExtractor for each
- **UsedTypeExtractor** — extracts all types used within a declaration

See `languages/java/extractors/` for the reference implementation.

### 3. Register in the language definition

```kotlin
// languages/newlang/NewLangDefinition.kt
object NewLangDefinition : LanguageDefinition {
    override val nodeMetrics = NewLangMetricMapping.nodeMetrics
    override val nodeExtractions = NewLangExtractionMapping.nodeExtractions
    override val dependencyMapping = NewLangDependencyMapping.dependencyMapping
}
```

### 4. Add tests

Create `src/test/kotlin/.../languages/newlang/NewLangDependencyTest.kt` with `@Nested` inner classes for each extraction aspect:

```kotlin
class NewLangDependencyTest {
    @Nested
    inner class PackageExtraction { ... }

    @Nested
    inner class ImportExtraction { ... }

    @Nested
    inner class DeclarationExtraction { ... }

    @Nested
    inner class ApiSupportCheck { ... }
}
```

### 5. Verify with dc-compare

Run dc-compare between DC main (legacy analyzer) and the DC branch integrating TSE for that language. Use the `/dc-compare` command (defined in `.claude/commands/dc-compare.md`).

## Used type concatenation order

When the `UsedTypeExtractor` collects used types for a declaration, it gathers them by category (inheritance, fields, annotations, etc.) and concatenates them into a list before calling `.toSet()`. The **concatenation order must match DC's legacy analyzer** for that language.

### Why order matters

DC's Levelizer breaks dependency cycles by picking the node with the fewest incoming edges. When nodes are tied, `minByOrNull` picks whichever it encounters first. Kotlin's `.toSet()` creates a `LinkedHashSet` that preserves insertion order, so the concatenation order propagates through DC's pipeline and affects which cycle edge gets cut, which determines `level` and `isCyclic` assignments.

A different concatenation order with the same types produces identical dependency data but can change DC's levelization output.

### How to match the order

1. Find DC's legacy analyzer in `DependaCharta/analysis/.../analyzers/<language>/`
2. Look for the `extractUsedTypes` method (or equivalent) where categories are concatenated
3. Use the same concatenation order in TSE's `UsedTypeExtractor`
4. If DC has no legacy analyzer for the language, use whatever order makes sense

### DC legacy concatenation orders

| Language | Order | DC file |
|---|---|---|
| **Java** | inheritance, variables, annotations, methodInvocations, constructorCalls, thrownTypes, fields, methods | `JavaAnalyzer.kt` |
| **Kotlin** | inheritance, properties, parameters, returnTypes, annotations, constructorCalls, callExpressions | `KotlinAnalyzer.kt` |
| **TypeScript** | typeIdentifiers (annotations and type predicates), constructorCalls, memberAccesses, extensions, relevantIdentifiers | `TypeScriptAnalyzer.kt` |
| **PHP** | constant reads, inherited, implemented, constant owners, return, argument, instantiations, properties, other types, static member owners, traits, attributes, `instanceof`, anonymous class headers, function calls, includes | `UsedTypesExtractor.kt` |
| **C#** | constructors, methods, casts, genericParams, genericConstraints, inherited, variables, objectCreations, memberAccesses, attributes, isTypeChecks | `CsharpAnalyzer.kt` |
| **C++** | processor list order: typeDecl, inheritance, methods, typeDef, alias, generic, define | `BodyProcessor.kt` |
| **Go** | for a function: parameter types, result types, methods called through a selector, functions called directly, package-qualified types; then for every declaration all type identifiers and qualified types in source order. The used types of a method are appended to its receiver type | `GoAnalyzer.kt` |
| **Python** | every name a binding gives a meaning, in source order, as the binding Python sees there (scopes of functions, comprehensions and class bodies, then the module, by position); one use per alternative binding in branches of one `if` or `try` | `PythonAnalyzer.kt` |
| **JavaScript** | Same as TypeScript (shared `UsedTypeExtractor`): typeIdentifiers, constructorCalls, memberAccesses, extensions, relevantIdentifiers, constraintTypes, typeAliasRhsTypes, jsxComponents. DC legacy was imports-only; TSE adds full used-type extraction. | `JavascriptAnalyzer.kt` |
| **Vue** | the template's tags in source order, marked `COMPONENT_TAG`; `<script setup>` and the template's expressions are an embedded source of the component | `VueAnalyzer.kt` |
| **Angular template** | pipes in source order; the elements are `AngularDeclaration.elements` | N/A — TSE-native, no DC legacy |
| **Delphi** | in `analyze()`: inheritance, parameters, returnTypes, fieldTypes, propertyTypes, constTypes, variableTypes, constructorCalls, methodCalls, castTypes, attributeTypes, genericConstraintTypes. The dependency parser reads Delphi through `delphiUnit()` instead, see "Delphi unit facts" | N/A — TSE-native, no DC legacy |
| **Rust** | supertraits, fields (named + tuple), parameters, returnTypes, genericBounds, whereBounds, associatedBounds, typeAliasRhs, constStaticTypes; then per-target `impl` folding appends the impl'd trait followed by the impl method-signature types | N/A — TSE-native, no DC legacy |
| **SQL** | in `analyze()`: the objects referenced (`FROM`, `JOIN`, `INTO`, `UPDATE`, `DELETE`, `MERGE`, `USING`, `INSERT`, `TRUNCATE`, `REFERENCES`, `EXEC`, `CALL`, `PERFORM`, the table of a trigger) and the routines called, in source order. The dependency parser reads SQL through `sqlScript()` instead, see "SQL script facts" | N/A — TSE-native, no DC legacy |

### Default exports of JavaScript and TypeScript

JavaScript and TypeScript report a default export alike (`DefaultExportClassifier`): `export default class Foo` or
`function Foo` is the declaration `Foo`; `export default Foo` a `REEXPORT` named `DEFAULT_EXPORT` that uses `Foo`; an
anonymous one (`export default {…}`, `export default () => 1`) and CommonJS `module.exports = …` or TypeScript
`export = …` a declaration `DEFAULT_EXPORT`, which the adapter names `default`.

## Namespace models: single-namespace vs multi-namespace languages

TSE's `DependencyResult` exposes two namespace-related fields: file-level `packagePath` (one list per file) and per-declaration `Declaration.parentPath`. How the two relate depends on the language, because DependaCharta (the sole consumer of the dependencies output) has two distinct models across its analyzers.

### Class 1 — single-namespace languages

One namespace per file. `packagePath` is authoritative; `parentPath` carries only in-file nesting (e.g., Kotlin inner classes) or is unused.

| Language | `packagePath` source | `parentPath` content |
|---|---|---|
| Java | `package_declaration` | empty |
| Kotlin | `package_header` | parent class chain only (package not duplicated) |
| Go | names of the package clauses, not a path; the adapter depends on them as the own package of the file and takes the directory of the file as its package path, where there is one | empty |
| Python / JavaScript / Vue | always empty; the adapter uses the file path | empty |
| Delphi | `unit` declaration | empty in `analyze()` (top-level types only); `delphiUnit()` gives a member type its `outerTypes` |
| SQL | always empty: an object is used by its name alone, without imports | in `analyze()` the schema an object is created in, or the package of a routine of a PL/SQL package body; `sqlScript()` gives the name as written and the default schema |

DC adapters for Class 1 build the node path as `packagePath + parentPath + name` (Kotlin) or `packagePath + name` (Java). The self-wildcard import is emitted once per file from `packagePath`.

### Class 2 — multi-namespace languages

Multiple top-level namespaces per file are legal, and nested namespaces scope their inner members. A single file-level `packagePath` cannot represent this — each declaration needs its own namespace chain.

| Language | `packagePath` source | `parentPath` content |
|---|---|---|
| C# | first declared namespace (informational only) | full namespace chain + parent class chain |
| C++ | first declared namespace (informational only) | full namespace chain + parent class chain, after a marker segment for a forward declaration, alias or implementation part |
| PHP | first declared namespace (informational only) | the namespace of the block a declaration stands in; for a `define`, the namespace its name gives |
| TypeScript ambient modules (planned) | file path | ambient module path per declaration |
| Rust | always empty (the module path follows from the `mod` declarations; the dependency parser builds the module tree from `rustModule()`) | in-file inline-`mod` chain (`mod a { mod b { … } }`) |

DC's C# adapter (`CSharpAnalyzer` on `feat/tse-csharp-integration`) **ignores `result.packagePath`** and derives everything from `declaration.parentPath`: the node's `pathWithName` is `parentPath + name`, scoped imports match on `parentPath`, and the self-wildcard import is emitted **per declaration** from its own `parentPath`. The C++ and PHP adapters (`CppAnalyzer`, `PhpAnalyzer`) do the same.

### Guidance when adding a new language

- If the language has one namespace per file (Class 1), populate `packagePath`; leave `parentPath` for in-file class nesting only.
- If the language allows multiple or nested namespaces per file (Class 2), populate `parentPath` with the full namespace-plus-parent-class chain. `packagePath` may still be filled in as a best-effort first-namespace hint, but consumers should treat it as informational.
- The DC adapter for a Class 2 language should read `declaration.parentPath` rather than `result.packagePath` for path construction and for emitting the per-declaration self-wildcard import.

## How DC consumes TSE output

DC's `DependencyResolverService` takes the `DependencyResult` and:

1. Builds a project dictionary mapping type names to full paths
2. Calls `Node.resolveTypes()` on each node — resolves used type names to actual project nodes via imports
3. Classifies resolved dependencies as internal vs external
4. Feeds resolved nodes into `CycleAnalyzer` (Tarjan's SCC) for cycle detection
5. Feeds the graph into `Levelizer` for architectural level assignment
6. Exports as cc.json

TSE's job is steps 1-2 of the legacy pipeline (parse + extract). Steps 3-6 remain in DC.
