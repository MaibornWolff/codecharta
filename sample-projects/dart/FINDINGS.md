# Dart

Report of 2026-12-03 (round 4, the first round for Dart). All numbers come from the runs in `output/` made on that day
with the CLI built from `feature/dart-language-support`, under `LC_ALL=C.UTF-8`. The expected values of
`EncounterResolver`, `EncounterEdgeCases` and the dependency edges were written down before the first run.

## Project
- Layout: a Flutter package `cellars_and_centaurs` (`pubspec.yaml` depends on `flutter`, `logging`, `uuid`,
  `json_annotation` and the path package `dice_bag`), the library barrel `lib/cellars_and_centaurs.dart`, the four layers
  below `lib/src/` (`domain/model`, `domain/service`, `adapter/persistence`, `application`) plus `adapter/ui` with two
  Flutter widgets, `test/creature_service_test.dart`, and `packages/dice_bag` as a second package. 37 `.dart` files, two
  `pubspec.yaml`. Nothing was compiled; `creature_entity.g.dart` is deliberately missing, as `build_runner` would write it.
- Dart identifiers are ASCII only, so the German type is `Zentaurenhoehle` with the field `ruestungsklasse`, in
  `zentaurenhoehle.dart`; comment and string keep their umlauts. No file is git-ignored apart from `output/`.
- Extension variants: none; every parser registers only `.dart` for Dart.
- Stress constructs, in Dart's spelling: aliased import as an import prefix (`import 'creature_entity.dart' as
  persistence`, 1), the barrel `domain/model/model.dart` imported whole with `hide` (2), the barrel
  `application/application.dart` with `export … show` that the persistence adapter and `Creature` import from (3, the
  upward edge and the cycle `Creature -> CreatureFacade -> CreatureService -> Creature`), `extends`, `with` a mixin,
  `implements` (4), `Repository<T>` (5), type position, instantiation, the static `CreatureFacade.standardCreatureType`
  and the annotation `@Roams` (6), domain and dto `Creature` both used in `CreatureFacade` (7), an unused import of
  `fightable.dart` in `CreatureUtil` (9), `dart:math`, `uuid`, `logging`, `json_annotation`, Flutter (10), the test file
  (11), `Dice`, `DiceRoll` and `rollD20` in one file, `Den` in `lair_den.dart` (12).
- Dart's own constructs: `part` / `part of` (`lair.dart`, `lair_den.dart`), a `part` whose generated file is missing
  (`creature_entity.dart`), a conditional import over three files (`creature_repository.dart`), an extension used as
  `creature.title` directly and through a barrel, an extension type (`CreatureId`), a mixin (`Galloping`), a sealed class
  hierarchy, records, object and record patterns, a `package:` import of the path package `dice_bag`.
- Flutter: `CreatureCard` renders a `SpeedBadge` of a second file with a collection `if`, a ternary and `.map()` inside
  the widget tree, and the text `Wandering centaur`.
- Not in the language: a fully qualified reference without an import (8; a prefixed name `dto.Creature` stands in), a
  `goto`, a preprocessor, a root namespace (the package is the root).

## Dependency parser
- `dependencyparser -nc $LANG_DIR -e output,FINDINGS.md` with and without `--include-tests`: exit 0. Default run 36 files,
  **90 file edges**, 150 leaves, 134 leaf edges; with tests 37 files, 91 file edges. No warning.

### Construct table

By the rules of `analysis/analysers/parsers/DependencyParser/docs/name-resolution/dart.md`: an import draws no edge, a
use does; a name used through a barrel points at the barrel's re-export leaf, which points on.

| # | construct | expected edge(s) | found | verdict |
| --- | --- | --- | --- | --- |
| 1 | prefix import `persistence.CreatureEntity` as type argument (`creature_repository.dart`) | -> `creature_entity.dart` | yes | ok |
| 2 | whole barrel `model.dart hide Lair, Den` (`creature_util.dart`) | -> `model.dart` (7 re-export leaves), `model.dart` -> each of 13 files | all | ok |
| 2 | unused import `fightable.dart` (`creature_util.dart`) | none | none | ok |
| 3 | `CreatureUtil` through `application.dart` (`persisted_creatures.dart`) | -> `application.dart` -> `creature_util.dart` | yes | ok |
| 3 | `CreatureFacade.standardCreatureType` through `package:…/application.dart` (`creature.dart`) | -> `application.dart`, upward, cyclic | yes, `isCyclic`, `isPointingUpwards` | ok |
| 4 | `Centaur extends Creature with Galloping`, `Creature implements Fightable`, `PersistedCreatures implements Creatures` | inheritance x2, implementation x2 | all, with the right usage | ok |
| 5 | `CreatureRepository extends Repository<persistence.CreatureEntity>` | -> `repository.dart` (inheritance), -> `creature_entity.dart` | both | ok |
| 6 | type position, `ArmorClass(armorClass)`, static member, `@Roams('cellar')` (`creature_facade.dart`) | -> `armor_class`, `creature_type`, `roams`, … (11 files) | all 11 | ok |
| 7 | domain `Creature` and `dto.Creature` in `CreatureFacade` | -> `creature.dart`, -> `dto/creature.dart` | both | ok |
| 10 | `Random`, `Uuid`, `Logger`, `JsonSerializable`, `StatelessWidget`, `Card`, … | none | none | ok |
| 10 | `package:dice_bag/dice_bag.dart` (`dice.dart`), a path dependency inside the analysed folder | -> `packages/dice_bag/lib/dice_bag.dart` | yes (`Dice`, `rollD20`) | ok |
| 11 | test file | skipped; with tests -> `lib/cellars_and_centaurs.dart` | as expected, 10 leaf edges into the library barrel | ok |
| 12 | `Dice` -> `DiceRoll`, `Dice` -> `rollD20` in one file | intra-file leaf edges | both | ok |
| D | `part 'lair_den.dart'`: `Lair` uses `Den`, `Den` uses `Creature` through the import of `lair.dart` | -> `lair_den.dart`; `lair_den.dart` -> `creature.dart` | both | ok |
| D | `part 'creature_entity.g.dart'` missing; `_$CreatureEntityFromJson` | none (documented limit) | none, no error | ok |
| D | conditional import `storage_stub.dart if (dart.library.io) … if (dart.library.js_interop) …` | -> each of the three files | all three | ok |
| D | extension `title` on `creature` directly (`creature_facade.dart`) and through `application.dart` (`creature_card.dart`) | -> `creature_description.dart`; -> `application.dart` | both | ok |
| D | `SpeedBadge(speed: speed)` used only as a constructor call in the widget tree | -> `speed_badge.dart` | yes | ok |
| D | library barrel `cellars_and_centaurs.dart` | -> 5 exported files, re-export leaves for all 22 names | as expected | ok |
| E | `EncounterResolver`: parameter types and `SpeedType.flying` in the body | -> `creature`, `dice`, `speed_type` | all three | ok |
| E | `EncounterEdgeCases`: `on NoSuchCreatureException`, `is Centaur`, `as Creature`, `<CreatureId>[]`, closure parameter `(Speed speed)`, `T extends Fightable`, record type `(HitPoints, ArmorClass)`, object pattern `Creature(:hitPoints)`, sealed subclasses with `CreatureId` and `Lair` fields, `@Roams` on a function, `Zentaurenhoehle` parameter, extension on `DiceRoll`, `SpeedType` in a switch expression | 13 files | all 13 | ok |

90 of 90 expected file edges found, no extra edge.

### False positives, cycles, upward edges
- No false edge. The extension `DiceRollChecks` adds `isCritical` and `beats`, which nothing calls, and draws no edge.
- Cycles are searched on declarations, so `isCyclic` marks the declaration cycles `Creature -> CreatureFacade ->
  CreatureService / CreatureDescription -> Creature` (9 file edges). A file-level search would also put `creature_util.dart`,
  `model.dart`, `centaur.dart` and `lair.dart` into the component; at declaration level `CreatureUtil` is in no cycle.
  Expected by design.
- Upward: `creature.dart -> application.dart` and `creature_util.dart -> creature_entity.dart`.

### Leaf kinds
- Classes, enums, top-level functions and re-exports have their own kinds; an `abstract interface class` is `interface`
  (`Fightable`, `Creatures`), an extension type `valueclass` (`CreatureId`, `Feet`). A mixin (`Galloping`, `Swimming`), an
  extension (`CreatureDescription`, `DiceRollChecks`) and a typedef (`Rule`) are `class`: the model has no kind of their
  own, decided 2026-12-03 like Rust's type alias.

### What Dart offers and what CodeCharta resolves
- Dart resolves names through libraries, their parts and their `import` / `export` directives; CodeCharta resolves
  `package:` URIs through the `pubspec.yaml` files of the analysed folder (and `pub`'s package config where present), so
  `package:dice_bag` finds the path package. It does not infer types: a member called on a value draws no edge to the
  class that declares it, and an extension member is matched by name.

## Unified parser
- `unifiedparser -nc $LANG_DIR -e output,FINDINGS.md`: exit 0, 37 of 37 `.dart` files analysed, the two `pubspec.yaml`
  reported as unsupported. `EncounterEdgeCases` was also run as 69 files of one construct each, `EncounterResolver` as one
  file per method, and three constructor probes.

### encounter_resolver.dart

| metric | expected (before the run) | reported | verdict |
| --- | --- | --- | --- |
| loc | 89 | 89 | ok |
| rloc | 71 | 71 | ok |
| comment_lines | 13 | 13 | ok |
| logic_complexity | 14 | 14 | ok |
| complexity | 21 | 21 | ok |
| number_of_functions | 6 | 6 | ok, the nested `initiativeOf` included |
| max / min / mean / median parameters | 5 / 0 / 1.5 / 1 | 5 / 0 / 1.5 / 1 | ok |
| max / min / mean / median complexity | 12 / 1 / 3.5 / 1.5 | 11 / 0 / 2.5 / 0.5 | documented: per function without the function itself |
| max / min / mean / median rloc | 30 / 1 / 9.0 / 5.5 | 30 / 1 / 8.83 / 5 | `initiativeOrder` 7, not 8: the line of the nested function counts for it alone |
| long_method | 2 | 2 | ok (`resolve` 30, `safeRoll` 11) |
| long_parameter_list | 1 | 1 | ok |
| message_chains | 1 | 1 | ok |
| excessive_comments | 1 | 1 | ok |

Per method: `resolve` 11 logic, `safeRoll` 2 logic and complexity 4 (the closure counts), `initiativeOrder` two
per-function entries, 7 and 1 rloc. The ternary, the `switch` with three `case` and a `default`, `else if`, `&&` and `||`
are counted as the rule says; the `default` adds nothing.

### encounter_edge_cases.dart

File level, expected / reported: loc 404 / 404, rloc 303 / 303, comment_lines 4 / 4, long_method 1 / 1 (`labelledBreak`),
message_chains 1 / 1, excessive_comments 0 / 0, parameters max / min 3 / 0 / 3 / 0, all ok; logic_complexity 44 / 51,
complexity 117 / 123, number_of_functions 70 / 69. 59 of 69 constructs match; the ten others explain both differences
exactly.

Columns: logic / named functions / complexity / highest parameter count.

| construct | expected | reported | verdict |
| --- | --- | --- | --- |
| nullCoalescing (`??`) | 0 / 1 / 1 / 1 | 1 / 1 / 2 / 1 | `??` counts, documented (SUMMARY, all languages 6) |
| throwExpression (`roll ?? (throw …)`) | 0 / 1 / 1 / 1 | 1 / 1 / 2 / 1 | same |
| optionalPositional (`penalty ?? 0` in the body) | 0 / 1 / 1 / 3 | 1 / 1 / 2 / 3 | same |
| nullAwareAssignment (`??=`) | 0 / 1 / 1 / 1 | 1 / 1 / 2 / 1 | counts like its long form, as decided for every language |
| switchExpressionGuard (`int value when value > 15 =>`) | 2 / 1 / 3 / 1 | 3 / 1 / 4 / 1 | a guard counts, as decided for the Rust match guard |
| switchStatementPattern (`case int roll when roll > 10:`) | 2 / 1 / 3 / 1 | 3 / 1 / 4 / 1 | same |
| ifCase (`if (value case int roll when roll > 10)`) | 1 / 1 / 2 / 1 | 2 / 1 / 3 / 1 | same |
| factoryConstructor (`factory Herd(int size) { if … }`) | 1 / 0 / 1 / - | 1 / 1 / 2 / 1 | a constructor with a body counts as a function (probes: also a generative and a named one with a block body); one without a body does not. My count left constructors out |
| abstractMethod (`int choose(List<Creature> foes);`) | 0 / 1 / 1 / 1 | 0 / 0 / 0 / - | bodyless declarations do not count, documented |
| externalFunction (`external int externalFunction(int roll);`) | 0 / 1 / 1 / 1 | 0 / 0 / 0 / - | same |

Matching as counted: `?.`, `!`, cascades (no message chain), `?..`, `...?`, collection `if`, `if … else` and `for`, switch
expressions with a `_` arm, a logical-or pattern `case 1 || 2:` (the `||` counts), an empty `case` falling through, record
destructuring and named records, object patterns, an exhaustive switch over a sealed class, `do … while`, `while (true)`
with `break`, labelled `break` and `continue`, `assert` with `&&`, nested ternaries, a ternary inside string
interpolation, `on … catch` three times, `is` / `is!` / `as`, `async` / `await`, `await for`, `async*` and `sync*`
generators, `yield*`, `late`, getter and setter (two functions), named, const and redirecting constructors and an
initializer list (no functions), operators, static and extension methods, extension-type members, a mixin method, an
enhanced enum, optional positional and named parameters, a typedef, a tear-off, closures, a local function, a generic
bound, `@Roams` on a function, a four-call message chain.

### Line counting
- `'cellar//dungeon'`, `'/* not a comment */'`, `'/// nor this'` and a `// …` line inside a `'''` string are code, not
  comments; a nested block comment `/* outer /* inner */ still */` is one comment line; `/** */` and `///` both count.
  loc, rloc and comment_lines are exact in both encounter files, the only ones counted line by line; the values of the
  other files look right.

### Other files
- Constructors without a body are no functions (`Creature`, `Centaur`, `HitPoints.init`), a factory with an arrow body is
  (`CreatureId.random`, `CreatureEntity.fromJson`); getters count (`SpeedType.leavesTheGround`, `Galloping.gallopFeet`).
- `??` in an initializer list counts (`creature.dart` 1, `dice_bag.dart` 1). `CreatureCard.build` gets logic 2 (collection
  `if`, ternary) and complexity 4 (with the `.map` closure). The test file reports 3 functions and complexity 5 (two
  closures).

## Domain language parser
- `domainlanguageparser -nc $LANG_DIR -e output,FINDINGS.md`: exit 0, 37 files, 310 distinct words. With
  `--exclude-tests` 36 files, the test file is gone.

### Expected words
All 17, summed over the files: creature 103, centaur 7, cellar 6, dungeon 7, armor 27, hit 34, points 22, speed 30, damage
18, lair 6, initiative 11, encounter 7, treasure 2, hoard 2, stable 12, dice 20, roll 106.

### Keyword, technical-word and framework leakage
- No Dart keyword appears, also not `extension`, `factory` or `operator` from the construct names of `EncounterEdgeCases`.
- `pubspec.yaml` depends on Flutter, so Flutter's words are left out. A copy without the Flutter dependency adds `key` 9,
  `build` 6, `context` 6 and `init` 3 and nothing else; `init` is the domain constructor `HitPoints.init`, lost with them.
- Leaking at MODERATE: `value` 42, `id` 36, `other` 16, `entity` 12, `json` 9, `repository` 9, `facade` 4, `20` 3; `util`,
  `exception`, `test`, `widget` do not leak. An analyzer directive (`// ignore: constant_identifier_names`) gives no word.

### Identifier splitting

| form | identifier | words found |
| --- | --- | --- |
| camelCase | `walkingSpeed` (`speed.dart`) | `walking`, `speed` |
| snake_case | `walking_speed` (test) | `walking`, `speed` |
| SCREAMING_SNAKE | `MAX_HIT_POINTS` | `max`, `hit`, `points` |
| PascalCase | `ArmorClass` | `armor` (`class` is a keyword) |
| Acronym | `XPValue` | `xp`, `value` |
| Digit | `d20Roll`, `rollD20` (`dice.dart`) | `roll`, `d20` 3, `20` 3 |
| Kebab in string | `'centaur-stable'` | `centaur`, `stable` |

### Comments and strings
- The planted doc comments, the line comment, the block comment and both strings are counted with the weights 3 / 2 / 1
  (identifier / comment / string): `cellar`, `beasts`, `dragons` 2 each from the `Creature` doc comment, `treasure`,
  `hoard` 2 from the block comment, `dungeon` 1 from the exception string. Commented-out code is read as prose (`ceiling`,
  `min` in `encounter_resolver.dart`).

### Test file handling
- Included by default (`stable` 7, `walking` 3, `chiron` 1), removed with `--exclude-tests`. The test name is the Dart
  idiom, a description string `'should save creature to the stable'`.

### German words
- All seven, whole: `zentaurenhöhle` 2, `verlies` 2, `rüstungsklasse` 2, `trefferpunkte` 2, `kreatur` 2, `größe` 1,
  `höhle` 1; the ASCII identifiers add `zentaurenhoehle`, `ruestungsklasse`, `bewohner`, `beschreibe`. German stop words
  leak: `die`, `dem`, `und`, `unter`, `jeder`, `liegt`, `der`.

## Changed since 2026-09-06
- Nothing to compare: Dart had no sample project before this round.

## Verdict

### Unified parser
- Good: a constructor counts as a function when it has a body, `factory Herd(…) { }` and `Den(this.depth) { }` alike, and
  `Herd._(this.size);` does not, as decided for Java's constructor bodies; my count had left constructors out
  (`encounter_edge_cases.dart`).
- Good: the line of a nested function counts for the nested function only (`initiativeOrder` 7 / `initiativeOf` 1 in
  `encounter_resolver.dart`), each line once, as decided 2026-12-03.
- Good: every file-level value of `encounter_resolver.dart`; loc, rloc and comment_lines, comment markers in
  strings, nested block comments; collection `if` / `for`, switch expressions, patterns, guards, `??=`, `on … catch`,
  generators, extension and extension-type members, getters and setters; `??` counting and per-function complexity without
  the function itself as documented.

### Dependency parser
- Missing: what the code uses of a generated part that is not there (`_$CreatureEntityFromJson` in
  `creature_entity.dart`), as documented; nothing else.
- Fixed 2026-12-03: an `abstract interface class` was kind `class`, an extension type too; they are `interface` and
  `valueclass` now. A mixin, an extension and a typedef stay `class` (decided 2026-12-03: no new kinds).
- Good: 90 of 90 file edges, no false one: import prefixes, whole-barrel imports with `hide`, `export … show`, re-export
  chains through two barrels, parts, conditional imports, extensions directly and through a barrel, the path package
  `dice_bag`, constructor calls in a widget tree, catch types, type tests, type arguments, closure parameter types,
  generic bounds, record types and patterns, sealed hierarchies, annotations; the usage kinds inheritance and
  implementation; the test file skipped by default; cyclic and upward flags.

### Domain language parser
- Fixed 2026-12-03: the analyzer directive `// ignore: constant_identifier_names` gave the word `ignore` (6,
  `creature.dart`, `hit_points.dart`, test); a directive gives no word now.
- Bad: the Flutter words also remove the domain word `init` (`HitPoints.init`). **Decision: ignore — `initState` is in
  nearly every stateful widget.**
- Bad: `entity`, `repository`, `facade`, `json` pass MODERATE; `rollD20` gives a bare `20`; German stop words and
  commented-out code leak, as in every language. **Decision: ignore, as decided for every language on 2026-10-12.**
- Good: all 17 expected and all 7 German words, umlauts whole in comments and strings; no Dart keyword; Flutter's own
  words left out in a Flutter package; every identifier form splits; weights consistent; test file included by default and
  removed with `--exclude-tests`.
