# Name resolution: Dart

Follows the Dart language specification, sections "Libraries and Scripts" (imports, exports, parts and their
namespaces), "Lexical Rules" on identifiers starting with `_`, and "Extensions", and the package resolution of the `pub`
tool. The rules shared by every language are in [README.md](README.md).

## Declarations

- A library is a `.dart` file with the parts its `part` directives name; a part has no library of its own. Its
  logical path is its file path below the analysis root without `.dart`: `lib/model/creature.dart` is
  `lib.model.creature`, `lib/creature.g.dart` is `lib.creature_g` (the dots of a file name become `_`, as in every
  language).
- A class, mixin, enum, extension, extension type, typedef, function, getter, setter or variable declared at the top
  level of a file
  has the file's path plus its name: `lib.model.creature.Creature`. A getter and a setter of one name are one
  declaration. A member of a class and everything inside a function belongs to the declaration around it.
- An `abstract interface class` is a leaf of the kind interface, an extension type one of the kind value class; a mixin,
  an extension and a typedef are of the kind class.
- An unnamed extension is a declaration named after the type it extends as written, `extension on List<int>`, as no
  other declaration can name it; unnamed extensions on the same type are one declaration with the members of all.
- A name that an `export` directive passes on is a declaration of the exporting file, of the kind re-export, named by
  the name it passes on, that depends on what it passes on: the declaration, or the re-export of the next library on
  the way (decision 2).

## URIs

The URI of an `import`, `export` or `part` directive means a file of the project:

1. `package:name/path` means `path` below the `lib` folder of the package `name`, as `pub` resolves it for the package
   of the writing file, the folder of its nearest `pubspec.yaml` (decision 5):
   1. the `.dart_tool/package_config.json` of that folder or of the nearest folder above it, as a workspace shares one,
      by the `rootUri` and `packageUri` of the package; a package it does not list, or puts outside the analysis root
      such as into the pub cache, means no file;
   2. without one, the first of `dependency_overrides` of `pubspec_overrides.yaml`, then `dependency_overrides`,
      `dependencies` and `dev_dependencies` of `pubspec.yaml` that names the package, if it gives a `path`;
   3. else the folder of the `pubspec.yaml` whose `name` is `name`, wherever in the analysis root it lies; of several
      packages of that name, the one that shares the longest folder path with the writing file.
2. A relative URI starts at the folder of the writing file; `../` steps out of it. One that leaves the analysis root
   means no file.
3. A `dart:` URI, any other scheme, a package no `pubspec.yaml` of the project declares and a file the run does not
   analyse mean no file: a library such as `dart:async` or `package:flutter/material.dart`. A name through it draws no
   edge.

A conditional import or export (`import 'a.dart' if (dart.library.io) 'b.dart'`) means each of its files (decision 3).

## Namespaces

- A library provides what its own files declare and what its `export` directives pass on. A name starting with `_` and
  an unnamed extension are private: only their own library sees them, and no export passes them on.
- `show A, B` lets only the listed names through an import or export, `hide A, B` every name but the listed ones.
- A name the library declares itself wins over one an export would pass on; of several exports that pass on the same
  name, the one with the fewest re-exports on its way to the declaration wins, then the first (Dart rejects a library
  where they mean different declarations).
- Libraries that export each other pass on to each other all they provide, as Dart does, whatever the order of their
  files.

An import binds names and draws no edge of its own; an edge comes from a use of the name.

## A simple name `N`

Looked up in this order; the first place that binds `N` wins:

1. The declaration it is written in: a member or a type parameter of the class, mixin, enum, extension or extension
   type it is in; a parameter of the member, top-level function, local function or closure it is in; a local variable
   or local function of a block it is in; a loop variable of its `for`; a catch variable of its catch block; a pattern
   variable of its `if`-case up to the `else`, or of its switch case. Such a name draws no edge (decision 1).
2. The library: what its files, the parts included, declare.
3. The imports without a prefix: what each provides, through its combinators. A name several provide means each of
   them.
4. None of these: no edge; it may be a member of `this`, see decision 4.

`dart:core` is imported by every library and declares nothing of the project.

## A qualified name `p.N`

- If `p` is the prefix of one or more imports of the library (`import 'model.dart' as model`), `p.N` is the name `N`
  those imports provide, through their combinators.
- Otherwise `p` is looked up as a simple name: `Creature.create()` and `CreatureType.dragon` are uses of `Creature` and
  `CreatureType`, and a `p` that is a local or a member draws no edge.

## Extensions

A member written after a dot (`.`, `?.`, `..`) is a use of every extension in scope that adds a member of that name:
the extensions of the own library and those the imports provide, prefixed or not. A simple name that no place binds is a
member of `this` and counts the same way (decision 4).

## Kinds of use

- A type after `extends`, `with`, a mixin's `on` or the `=` of a mixin application class (`class C = Base with M;`) is
  used as `inheritance`, one after `implements` as `implementation`.
- Every other use is `usage`.

## Probes

Each rule is tested by a probe under `sample-projects/regression/dart/`.

| Rule | Probe | Today |
| --- | --- | --- |
| URIs 1: `package:` means the package's `lib` folder | `spec-package-import` | ok |
| URIs 1: a package by its name, wherever it lies | `spec-workspace-package` | ok |
| URIs 2: a relative URI | `spec-relative-import` | ok |
| URIs 3: a platform library or another package | `spec-library-import` | ok |
| URIs, decision 3: the files of a conditional import | `spec-conditional-import` | ok |
| Declarations: a top-level function and variable | `spec-top-level-function` | ok |
| Declarations: an unnamed extension | `spec-unnamed-extension` | ok |
| Declarations, decision 2: an export passes on re-export leaves | `spec-export-barrel` | ok |
| Declarations, decision 2: the combinators of an export | `spec-export-show` | ok |
| Declarations, decision 2: a re-export of a re-export | `spec-export-chain` | ok |
| Declarations, decision 3: a conditional export | `spec-conditional-export` | ok |
| Declarations: unnamed extensions on the same type | `spec-extension-same-type` | ok |
| Namespaces: libraries that export each other, whatever their names | `spec-export-cycle-a`, `spec-export-cycle-z` | ok |
| Namespaces: a part shares the scope and imports of its library | `spec-part` | ok |
| Namespaces: a private name | `spec-private-name` | ok |
| Namespaces: `show` and `hide` on imports | `spec-show-hide` | ok |
| Namespaces: an import alone draws no edge | `spec-unused-import` | ok |
| Simple name 1, decision 1: a parameter, local or member | `spec-local-binding` | ok |
| Simple name 1, decision 1: a local binds in its own member only | `spec-member-scope` | ok |
| Simple name 1, decision 1: a local binds in its block, a loop, catch or case variable in its branch | `spec-block-scope` | ok |
| URIs 1.1, decision 5: the package config decides alone, also against a project package | `spec-package-config` | ok |
| URIs 1.2: an override of `pubspec_overrides.yaml` before a path dependency | `spec-dependency-override` | ok |
| URIs 1.2: a path dependency picks one of two packages of a name | `spec-path-dependency` | ok |
| Simple name 1: the variables of a pattern, also in a for-in loop | `spec-pattern-variable` | ok |
| Simple name 2: the library before its imports | `spec-own-over-import` | ok |
| Qualified name: an import prefix | `spec-prefix-import` | ok |
| Qualified name: a static member or enum value | `spec-static-member` | ok |
| Extensions, decision 4: a member after a dot | `spec-extension-member` | ok |
| Extensions, decision 4: a member of `this` | `spec-extension-implicit-this` | ok |
| Extensions: an unnamed extension is private | `spec-extension-unnamed-private` | ok |
| Kinds of use: `extends`, `with`, `on` and `implements` | `spec-inheritance` | ok |
| Kinds of use: a mixin application class | `spec-mixin-application` | ok |

## Not supported

- The type of an expression is not inferred: a member called on a value draws no edge, and an extension member is
  matched by its name alone, so a name that the receiver's own type declares too points at the extension as well.
- A `rootUri` with a scheme in `package_config.json` means a package outside the analysis root, even a `file:` URI that
  points into it.
- Generated files that are not in the analysed folder (`*.g.dart`, `*.freezed.dart` left out by `.gitignore`) declare
  nothing, so what the code uses of them draws no edge; run `dart run build_runner build` and `flutter gen-l10n` before
  the analysis.

## Decisions

1. A name binds where Dart scopes it: a member or type parameter of a class in the whole class, a parameter in its
   whole function, a local in the block it is declared in, also before its declaration, as Dart rejects a use there
   anyway (decided 2026-11-26, narrowed from the whole member to the block on 2026-12-03).
2. A name an `export` passes on is a re-export declaration of the exporting file: a use through the library points at
   it, and it points at what it passes on, as a TypeScript `export *` and a Python `__init__.py` do (decided
   2026-11-26).
3. The files of a conditional import or export are alternatives, of which only the platform decides, and a use points
   at each of them, as a Go name points at every build-tag variant (decided 2026-11-26).
4. A member name written after a dot, or a simple name that no place binds, is a use of every extension in scope that
   adds a member of that name, as an extension method is the only kind of member an import brings in (decided
   2026-11-26).
5. `.dart_tool/package_config.json` and `pubspec_overrides.yaml` are read even where `.gitignore` leaves them out, as
   they are how `pub` resolves the packages; a dependency given by version says nothing, as in a workspace
   it means the workspace's own package (decided 2026-12-03).
