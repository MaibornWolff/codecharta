# VBA, VB6 and Access

Report of 2026-12-03 (round 4, the first round for VBA). All numbers come from the runs in `output/` made on that day
with the CLI built on 2026-11-30 from `main`, under `LC_ALL=C.UTF-8`. The expected values of `EncounterResolver`,
`EncounterEdgeCases`, the layouts, the macros and the dependency edges were written down before the first run.
Rerun of 2026-12-09 for `unifiedparser` and `domainlanguageparser`: the code behind a layout now counts as a module
does, and a layout's loc is every line of its file; the rows of the layouts and the domain word sums are from that run.

## Project
- Layout: `access/` is the folder `CodeChartaExport.bas` writes for an Access application "Cellars and Centaurs":
  `vba/` with 23 standard, class and form modules, `forms/` with two layouts, `reports/` with one, `macros/` with an
  Access 2010 macro (XML) and an older one (action rows), `queries/` with three queries. `vb6/` holds a VB6 form and its
  module. 35 files; tables are not exported, as with the real export.
- Bytes as Access writes them: Windows line endings everywhere, modules and queries in the Windows code page (cp1252),
  `rptBestiary.report` in UTF-16 with a byte order mark. `.gitattributes` keeps both folders byte for byte.
- VBA has no packages, so the layers live only in the names: the export puts every module into `vba/`. The modules use
  the Access naming of the field (`mod…`, `Form_frm…`, `frm…`, `rpt…`, `qry…`, `mcr…`, controls `txt…`, `cbo…`,
  `cmd…`, `lbl…`), classes are PascalCase.
- The domain model in VBA's terms: classes for the model types, `IFightable`, `ICreatures` and `IRepository` as
  interfaces (`'@Interface`, implemented with `Implements`), `CreatureType` and `SpeedType` as enums in a standard
  module, `NoSuchCreatureError` as an error number and a `Sub` that raises it, `Centaur` holding a `Creature` because
  VBA has no inheritance, `CreatureFacade` with a default instance (`VB_PredeclaredId`).
- Stress constructs, in VBA's spelling: implementation by `Implements` (4), a repository of `Variant` instead of
  `Repository<T>` (5), type position, `New` only (`PersistedCreatures` in `CreatureFacade`), the default-instance member
  `CreatureFacade.StandardCreatureType` (6), a module-qualified call `modDice.RollMany` (8), `Err.Raise`, `DAO`,
  `CreateObject`, `Collection` (10), the Rubberduck test module `CreatureServiceTests.bas` (11), `DiceRoll`, `RollD20`
  and `RollMany` in `modDice.bas`, `modModel` in the file `CreatureKinds.bas` (12), the cycle `Creature ->
  CreatureFacade -> CreatureService -> Creature` (3).
- Access's own constructs: a form module and its layout, record and row sources as names and as SQL, a subform, control
  and event expressions, `[Event Procedure]`, an event naming a submacro, a macro embedded in an event, a validation
  rule, a report footer, `DoCmd.OpenForm`/`OpenReport`/`Close`/`RunMacro`/`OutputTo`, `Forms!`, `AllForms(…)`, the
  domain functions `DCount` and `DSum`, `Application.Run` and `Eval` with routine names in strings, queries reading
  queries inside the parentheses Access writes around joins, a query calling a VBA function and naming a form control.
- Not in the language: aliased, wildcard and unused imports (1, 2, 9: VBA has no imports, every module sees every
  other), inheritance (4), generics (5), annotations (6, only Rubberduck's comments), two declarations of one name in one
  project (7: "Ambiguous name detected"), lambdas and nested functions, `try`/`finally` (`On Error GoTo` and a label
  stand in), a block comment (a comment continued with ` _` stands in).
- No Excel or Word part: their document modules and sheet code names are covered by the probes and the Northwind run.

## Dependency parser
- `dependencyparser -nc $LANG_DIR -e output,FINDINGS.md` with and without `--include-tests`: exit 0, no warning. Both
  runs 35 files, **90 file edges**, 49 leaves, 102 leaf edges; the test module is in both.

### Construct table

By the rules of `analysis/analysers/parsers/DependencyParser/docs/name-resolution/vba.md`.

| # | construct | expected edge(s) | found | verdict |
| --- | --- | --- | --- | --- |
| 3 | `CreatureFacade.StandardCreatureType` (default instance, `Creature.cls`) | -> `CreatureFacade.cls`, cyclic | yes, `isCyclic` | ok |
| 4 | `Implements ICreatures` / `IRepository` (only there) | implementation | `usage=implementation` | ok |
| 4 | `Implements IFightable` in `Creature` and `Centaur`, also `ByVal target As IFightable` | implementation | `usage=usage` | wrong, see verdict |
| 5 | `CreatureRepository` implements `IRepository` of `Variant` | -> `IRepository.cls`, `CreatureEntity.cls` | both | ok |
| 6 | type position, `New PersistedCreatures` only, enum values `ctMonstrosity`, `stWalking` | -> the class, -> `CreatureKinds.bas` | all, `PersistedCreatures` as `instantiation` | ok |
| 8 | `modDice.RollMany(…)` (`Dice.cls`) | -> `modDice.bas#RollMany` | yes | ok |
| 10 | `Err`, `DAO.Recordset`, `CreateObject`, `Collection`, `Scripting.Dictionary` | none | none | ok |
| 11 | `CreatureServiceTests.bas` | skipped by default | analysed: 4 edges in the default run | missing, see verdict |
| 12 | `RollMany -> DiceRoll` in one file; `modModel` in `CreatureKinds.bas` | intra-file leaf edge; leaves named by `VB_Name` | both | ok |
| A | `Form_frmCreature.cls` and `frmCreature.form` | module -> layout, layout -> module (`[Event Procedure]`) | both, cyclic | ok |
| A | `RecordSource ="qryCreatures"`, row source SQL, `Me.RecordSource = "qryCentaurStable"` | -> both queries | yes | ok |
| A | `SourceObject ="Form.sfrmSpeeds"` (a form without module) | -> `sfrmSpeeds.form` | yes | ok |
| A | control expressions `=ToHitPointText(…)`, `=RollInitiativeForAll()` | -> `CreatureUtil.bas`, `modNavigation.bas` | both | ok |
| A | `OnClose ="mcrStable.CloseStable"`, embedded `OpenQuery` | -> `mcrStable.macro`, -> `qryCentaurStable.sql` | both | ok |
| A | `[Forms]![frmCreature]` in a record source (`sfrmSpeeds`), a query, a macro condition | -> `Form_frmCreature.cls` | all three | ok |
| A | `DSum(…, "qryTreasureHoard")` in a report expression | -> `qryTreasureHoard.sql` | yes | ok |
| A | `DoCmd.OpenForm`, `DoCmd.Close acForm`, `Forms!frmCreature`, `AllForms("frmCreature")` | -> `Form_frmCreature.cls` | yes | ok |
| A | `DoCmd.OpenReport "rptBestiary"` (no report module) | -> `rptBestiary.report` | yes | ok |
| A | `DoCmd.RunMacro "mcrStable.OpenStable"`, `DCount(…, "qryCentaurStable")`, `OutputTo acOutputQuery` | -> macro, -> queries | all | ok |
| A | `Application.Run "modDice.RollD20"`, `Eval("RollD20() + 2")` | -> `modDice.bas#RollD20` | yes | ok |
| A | XML macro: `OpenForm`, `WhereCondition` with `[Forms]!`, `OpenQuery`, `RunCode`, `CloseWindow`, `DCount` in a condition | -> form module, query, `modNavigation.bas` | all | ok |
| A | action-row macro: `RunMacro`, `OpenReport`, `DCount` in a condition | -> `mcrStable.macro`, `rptBestiary.report`, `qryCreatures.sql` | all | ok |
| A | `OnError` jumping to the submacro `Bolted` | none | none | ok |
| A | queries: `FROM qryCreatures`, joins in parentheses, `ToHitPointText(…)`, `[Forms]![frmCreature]![cboCreatureType]` | -> queries, `CreatureUtil.bas`, `Form_frmCreature.cls` | all | ok |
| A | `FROM tblCreatures` (a table, not exported) | none | none | ok |
| V | VB6 form calling `BestiaryNames()` and `RollForCentaur()` | -> `modBestiary.bas` | yes | ok |
| E | `EncounterResolver`: `As Creature`, `As Speed`, `As Dice` | -> 3 files | all | ok |
| E | `EncounterEdgeCases`: `TypeOf … Is Centaur`, `As Creature`, `RollD20()`, `Application.Run`, `Eval` | -> 3 files | all | ok |
| D | `Zentaurenhöhle.cls` (cp1252, umlaut in the file and the `VB_Name`) | -> `Centaur.cls` | yes | ok |

90 of 90 expected file edges found, no extra edge; 86 of them would remain if the test module were skipped.

### False positives, cycles, upward edges
- No false edge: a name in `CreateObject`, `CallByName`, a field of a `DAO` record (`records!Name`) or a `With` member
  draws none.
- Cycles: `Creature -> CreatureFacade -> CreatureService / PersistedCreatures -> Creature`, through `CreatureUtil` too
  (`Summary` takes a `Creature`); the form module and its layout; `frmCreature.form -> mcrStable.macro ->
  Form_frmCreature.cls`; `modNavigation.bas -> mcrStable.macro -> modNavigation.bas` (`RunCode`). All are real.
- Upward: `Creature -> CreatureFacade`, `Form_frmCreature.cls -> frmCreature.form`, `modNavigation.bas ->
  mcrStable.macro`, `qryCentaurStable.sql -> CreatureUtil.bas` and `-> Form_frmCreature.cls`. The export's folders are
  object types, not layers, so these say little.

### Leaf kinds
- A class module is `class`, also the three interfaces: VBA has no interface declaration, any class can be implemented.
  A standard module gives one leaf per routine (`function`), constant and variable (`variable`), enum (`enum`) and `Type`
  (`class`). A layout, a macro and a query are one `class` leaf each (`frmCreature_form`, `mcrStable_macro`,
  `qrycentaurstable`), as `vba.md` says.

### What VBA offers and what CodeCharta resolves
- VBA resolves every name at compile time within one project; CodeCharta follows that without the compiler. Access
  resolves forms, reports, queries and macros by name at run time; CodeCharta resolves the literal names, and a name in a
  variable stays unresolved, as documented.

## Unified parser
- `unifiedparser -nc $LANG_DIR -e output,FINDINGS.md`: exit 0, 35 of 35 files analysed (`.bas`, `.cls`, `.frm`,
  `.form`, `.report`, `.macro`, `.sql`). `EncounterResolver` and `EncounterEdgeCases` were also run as one file per
  function, and small probes isolated each difference.

### EncounterResolver.cls

| metric | expected (before the run) | reported | verdict |
| --- | --- | --- | --- |
| loc | 95 | 95 | ok |
| rloc | 76 | 77 | wrong: the second line of the comment continued with ` _` counts as code |
| comment_lines | 14 | 13 | wrong: same line |
| logic_complexity | 14 | 15 | wrong: `Case Else` adds 1 |
| complexity | 19 | 20 | follows from logic_complexity |
| number_of_functions | 5 | 5 | ok |
| max / min / mean / median parameters | 5 / 0 / 1.6 / 1 | 5 / 0 / 1.6 / 1 | ok |
| max / min / mean / median complexity | 12 / 1 / 3.8 / 2 | 12 / 0 / 3.0 / 1 | per function without the function itself, as documented; then 11 expected, 12 by `Case Else` |
| max / min / mean / median rloc | 30 / 1 / 10.8 / 9 | 31 / 1 / 11.0 / 9 | `Resolve` holds the continued comment |
| long_method | 1 | 1 | ok |
| long_parameter_list | 1 | 1 | ok |
| message_chains | 1 | 1 | ok |
| excessive_comments | 1 | 1 | ok |

Per function, logic: `Resolve` 12 (expected 11: `If`, `ElseIf`, `For Each`, a one-line `If`, `And`, `Do While`, three
`Case`, `IIf`, `Or`), `SafeRoll` 2 (`On Error GoTo`, one-line `If`), `InitiativeOrder` 1, `Describe` and `IsEmpty` 0.
VBA has no lambda and no nested function, so `SafeRoll` and `InitiativeOrder` lack them.

### EncounterEdgeCases.cls

File level, expected / reported: loc 294 / 294, rloc 244 / 244, comment_lines 3 / 3, number_of_functions 47 / 47,
logic_complexity 32 / 34, complexity 79 / 81, parameters max / min 3 / 0 / 3 / 0, long_method 0 / 0,
long_parameter_list 0 / 0, message_chains 1 / 1, excessive_comments 0 / 0. 45 of 47 functions match; the two others
explain the difference exactly.

Columns: logic / named functions / complexity / highest parameter count.

| construct | expected | reported | verdict |
| --- | --- | --- | --- |
| SelectCaseRanges (`Case Is >= 20`, `Case 10 To 19`, `Case 1, 2, 3`, `Case Else`) | 3 / 1 / 4 / 1 | 4 / 1 / 5 / 1 | wrong: `Case Else` counts; each other `Case` form counts once |
| BitwiseAnd (`(flags And 4) = 4`) | 0 / 1 / 1 / 1 | 1 / 1 / 2 / 1 | bad: VBA writes bitwise and logical `And` alike, the parser counts both |

Matching as counted: `Do … Loop Until`, `Do Until … Loop`, `While … Wend`, a bare `Do … Loop` with `Exit Do`, `For …
Step -1` with `Exit For`, `ElseIf` chains, `If … Then … Else` on one line, nested `IIf`, `Choose` and `Switch` (no
complexity), `Xor`, `Eqv`, `Imp`, `And Not … Or`, `Like`, `TypeOf … Is`, `Debug.Assert` with `And`, `On Error Resume
Next` and `On Error GoTo 0` (nothing), `On Error GoTo` a label or a line number (one each), `Resume Next`, `GoSub …
Return`, `GoTo`, `On … GoTo` (nothing), line numbers, `With`, `Optional` and `ByRef` parameters, `ParamArray`, `Static`
locals and a `Static Function`, `Property Get`/`Set`/`Let` (one function each), `Friend`, `Event` and `RaiseEvent` (the
event is no function), `Class_Initialize` and `Class_Terminate`, `Declare PtrSafe` in an `#If VBA7` (no function), a
function in both branches of `#If` (two functions), a one-line `If` nested in a one-line `If` after a colon (two), type
suffixes `%` `$`, a date literal, `ReDim Preserve`, `Erase`, `CallByName`, a chain of four calls.

### Layouts, macros and VB6

| file | metric | expected | reported | verdict |
| --- | --- | --- | --- | --- |
| `frmCreature.form` | number_of_controls | 8 (the header label included, the default styles not) | 8 | ok |
| | rloc | 28: two control sources, the validation rule, the `OnClick` expression, the row source SQL, the embedded action, and the 22 of the code behind | 28 | right sum, wrong parts: the validation rule is not read, the row source counts 2 |
| | logic_complexity | 3 (`IIf`, `And` in the validation rule, the `If` of the code behind) | 2 | missing: the validation rule |
| | functions | 3, the routines of the code behind, as in `Form_frmCreature.cls` | 3 | ok |
| | loc | 143, every line, the code behind included | 143 | ok |
| `sfrmSpeeds.form` | rloc / controls | 1 / 2 | 2 / 2 | bad: a record source SQL counts once per line `SaveAsText` wraps it into |
| | loc | 34 | 34 | ok |
| `rptBestiary.report` (UTF-16) | rloc / controls / logic | 3 / 4 (the page footer included) / 0 | 3 / 4 / 0 | ok |
| | loc | 57 | 57 | ok |
| `mcrStable.macro` (XML) | rloc / comment_lines / functions / logic | 8 / 1 / 3 / 2 | 8 / 1 / 3 / 2 | ok |
| `AutoExec.macro` (action rows) | rloc / comment_lines / functions / logic | 3 / 1 / 0 / 1 | 3 / 1 / 0 / 1 | ok |
| `frmBestiary.frm` (VB6) | functions / logic | 2 / 2 | 2 / 2 | ok |
| | rloc / comment_lines | 19 / 1, the code behind the layout | 46 / 2 | bad: every line of the layout counts as code, its generated `'Windows Default` as a comment |

### Line counting
- A string holding `'` or `Rem` is code, `Rem` starts a comment also after a colon, the trailing `'True` of the class
  header is a comment line; loc, rloc and comment_lines of `EncounterEdgeCases.cls` are exact.
- A comment continued with ` _` counts only its first line as a comment, the second as code (`CreatureUtil.bas`,
  `EncounterResolver.cls`); a probe with nothing else confirms it.
- Windows line endings, cp1252 and UTF-16 change no count.

### Other files
- Every class module counts its `VERSION` / `BEGIN` / `END` header and its `Attribute` lines as code, nine lines the
  VBA editor never shows: `CreatureEntity.cls` reports rloc 16 for five field lines. A standard module carries one
  `Attribute` line.
- An interface method without a body is a function (`IFightable.cls` 2, `IRepository.cls` 3), as a VBA editor would
  show it; `Class_Initialize` counts.
- The queries report rloc 3 and `number_of_views` 0: an Access query is a view to the dependency parser, but the
  unified parser counts only `CREATE VIEW`.

## Domain language parser
- `domainlanguageparser -nc $LANG_DIR -e output,FINDINGS.md`: exit 0, 35 files, 237 distinct words. With
  `--exclude-tests` still 35 files: the test module stays.

### Expected words
All 17, summed over the files: creature 64, centaur 28, cellar 12, dungeon 8, armor 14, hit 22, points 18, speed 21,
damage 14, lair 5, initiative 22, encounter 6, treasure 4, hoard 15, stable 50, dice 7, roll 102.

### Keyword, technical-word and naming-prefix leakage
- No VBA keyword appears, nor anything of the class header (`VERSION`, `MultiUse`, `Attribute`, `VB_Name`).
- The Access prefixes are dropped from identifiers (`frm`, `txt`, `cbo`, `cmd`, `lbl`, `sfrm`, `rpt`, `mcr`, `mod`) and
  in query files (`qryCreatures.sql` gives `creatures`, `tblHoards` gives `hoards`), but not from the SQL inside a
  layout: `qry` 3 (`frmCreature.form`, row source) and `tbl` 3 (`sfrmSpeeds.form`, record source).
- The enum member prefixes leak: `ct` 24, `st` 15 (`CreatureKinds.bas`, `ctMonstrosity`, `stWalking`).
- Rubberduck annotations give words: `interface` 6 (`'@Interface` in the three interfaces), `folder` 2 and `method` 2
  (test module), as Dart's analyzer directives did before they were left out.
- The VB6 layout's generated comment gives `windows` 2.
- Leaking at MODERATE as everywhere: `value` 30, `repository` 14, `entity` 10, `assert` 7, `facade` 1; `20` 3 from
  `d20Roll`. The ProgIDs in `CreateObject` give `scriptlet`, `scripting`, `dictionary`, `rubberduck` 1 each.

### Identifier splitting

| form | identifier | words found |
| --- | --- | --- |
| camelCase | `walkingSpeed` (`Speed.cls`) | `walking`, `speed` |
| snake_case | `walking_speed` (test) | `walking`, `speed` |
| SCREAMING_SNAKE | `MAX_HIT_POINTS` | `max`, `hit`, `points` |
| PascalCase | `ArmorClass` | `armor`, `class` |
| Acronym | `XPValue` | `xp`, `value` |
| Digit | `d20Roll` (`Dice.cls`), `RollD20` (`modDice.bas`) | `20`, `roll`; `roll`, `d20` |
| Kebab in string | `"centaur-stable"` | `centaur`, `stable` |

### Comments and strings
- The planted comments and strings are counted with the weights 3 / 2 / 1 (identifier / comment / string): `cellar`,
  `beasts`, `dragons` 2 each from the `Creature` comment, `dungeon` 1 from the error message, `treasure` 2 from the
  first line of the continued comment in `CreatureUtil.bas`. Its second line, `a creature guards.`, gives no word.
- Captions and messages of layouts and macros count as strings (`Wandering centaur`, `The centaurs bolted from the
  stable`), the macro comments as comments; the XML of `mcrStable.macro` gives no XML word.

### Test file handling
- `CreatureServiceTests.bas` is included by default (`stable` 5, `walking` 3) and also with `--exclude-tests`: nothing
  marks a VBA test module as a test.

### German words
- All seven, whole, read from cp1252: `zentaurenhöhle` 3, `verlies` 2, `rüstungsklasse` 5, `trefferpunkte` 2,
  `kreatur` 2, `größe` 1, `höhle` 1; `bewohner`, `beherberge`, `beschreibe` from the identifiers. German stop words leak:
  `die`, `dem`, `und`, `unter`, `jeder`, `liegt`, `der`.

## Changed since 2026-09-06
- Nothing to compare: VBA had no sample project before this round.

## Verdict

### Unified parser
- Wrong: `Case Else` adds 1 to the complexity (`EncounterResolver.Resolve`, `EncounterEdgeCases.SelectCaseRanges`);
  the counting rule and every other language leave the default branch out. The parser docs say "every `Case`".
- Wrong: the line after a comment that ends in ` _` is a comment in VBA but counts as code (`CreatureUtil.bas`,
  `EncounterResolver.cls`: rloc +1, comment_lines -1).
- Missing: a validation rule is no expression to the unified parser: neither its line nor its `And` counts
  (`frmCreature.form`, `ValidationRule =">=0 And <=30"`).
- Bad: a VB6 form counts every line of its layout as code and its generated comment as a comment (`frmBestiary.frm`
  rloc 46 for 19 lines of code), unlike an Access layout, which counts only its logic.
- Bad: the class header and `Attribute` lines count as code in every class module (nine lines each).
- Bad: a record or row source counts as many lines as `SaveAsText` wraps it into at 80 characters, not its SQL lines.
- Bad: a bitwise `And` counts like a logical one (`EncounterEdgeCases.BitwiseAnd`); the syntax cannot tell them apart.
- Good: all else in `EncounterResolver.cls` and 45 of 47 constructs of `EncounterEdgeCases.cls`; the control count with
  header and footer sections and without the default styles; the expressions and SQL of layouts, the code behind a
  layout as its module counts it, embedded macros, both macro formats; UTF-16, cp1252 and Windows line endings; `Rem`,
  comment markers in strings, `#If` branches, `Declare`.

### Dependency parser
- Missing: a VBA test module is no test, so the default run draws its 4 edges (`CreatureServiceTests.bas`, a Rubberduck
  `'@TestModule` in the export's `vba/` folder). The export puts tests next to the code, so neither a folder nor a name
  convention marks them.
- Wrong: an `Implements` line loses its kind when the class also names the interface elsewhere, which every
  implementation of a method taking the interface does (`Creature` and `Centaur -> IFightable` are `usage`). Java keeps
  `implementation` for the same shape (probe). `New` falls back to `usage` in the same way, as it does in Java.
- Good: 90 of 90 file edges, no false one: default instances, module-qualified calls, enum values, `Implements`, `New`,
  `TypeOf`, the form module and its layout, record and row sources as names and SQL, subforms, control and event
  expressions, `[Event Procedure]`, events naming a submacro, embedded macros, both macro formats, `DoCmd`, `Forms!`,
  `AllForms`, domain functions in VBA, layouts and macro conditions, `Application.Run`, `Eval`, queries on queries in
  join parentheses, VBA functions and form controls in queries, a VB6 form, a module in cp1252 with an umlaut in its
  name; leaves named by `VB_Name`.

### Domain language parser
- Missing: the second line of a comment continued with ` _` gives no word (`CreatureUtil.bas`, `a creature guards.`).
- Bad: the SQL inside a layout keeps the Access prefixes `qry` and `tbl`, which query files drop (`frmCreature.form`,
  `sfrmSpeeds.form`).
- Bad: the enum member prefixes `ct` and `st` lead the word list of `CreatureKinds.bas` (24 and 15).
- Bad: Rubberduck annotations give words (`interface`, `folder`, `method`), as Dart's analyzer directives did.
- Bad: `--exclude-tests` keeps the VBA test module, from the same cause as in the dependency parser.
- Bad: `value`, `repository`, `entity`, `facade` pass MODERATE; `d20Roll` gives a bare `20`; German stop words leak, as
  in every language.
- Good: all 17 expected and all 7 German words, umlauts whole from cp1252; no keyword and nothing of the class header;
  the Access prefixes dropped from identifiers and query files; captions, messages and macro comments of layouts and
  macros, from UTF-16 and from Access's XML; every identifier form splits.
