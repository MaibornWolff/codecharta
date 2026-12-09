# Unified Parser

**Category**: Parser (takes in source code and outputs cc.json)

The Unified Parser is parser to generate code metrics from a source code file or a project folder without relying on tools other than CodeCharta. It generates either a cc.json or a csv file.

## Supported Languages

| Language     | Supported file extensions              |
|--------------|----------------------------------------|
| Javascript   | .js, .cjs, .mjs                        |
| Typescript   | .ts, .cts, .mts                        |
| TSX          | .tsx                                   |
| Java         | .java                                  |
| Kotlin       | .kt, .kts                              |
| C#           | .cs                                    |
| C++          | .cpp, .cc, .cxx, .c++, .hh, .hpp, .hxx |
| C            | .c, .h                                 |
| Objective-C  | .m                                     |
| Python       | .py                                    |
| Go           | .go                                    |
| PHP          | .php                                   |
| Ruby         | .rb                                    |
| Swift        | .swift                                 |
| Bash         | .sh                                    |
| Vue          | .vue                                   |
| Delphi       | .pas, .dpr                             |
| Rust         | .rs                                    |
| Dart         | .dart                                  |
| Angular/HTML | .html                                  |
| SQL          | .sql, .pks, .pkb, .pls                 |
| VBA          | .bas, .cls                             |
| VB6 forms    | .frm                                   |
| Access forms and reports | .form, .report             |
| Access macros | .macro                                |

Every `.html` file is read as an Angular template, by this parser as by `dependencyparser` and
`domainlanguageparser`; exclude the `.html` files that are no templates of an Angular application, such as
reports or documentation, with `-e`.

SQL covers ANSI SQL, T-SQL, PL/SQL, PL/pgSQL and MySQL in one go, without choosing a dialect. Procedures,
functions and triggers with a body count as functions, MySQL's single-statement routines included; branches, loops,
the `WHEN`s of a `CASE`, `IIF`, `EXIT WHEN`, `CONTINUE WHEN`, exception handlers and `AND`/`OR` add to the
complexity. The `END` line of a routine, and in PostgreSQL the line with the closing `$$`, counts for its rloc no more
than a closing brace does.

VBA covers the modules and classes that Access, Excel and Word export, form and report code included; VB6 forms
(`.frm`) are measured behind their layout. Subs, functions and property procedures count as functions; branches, every
`Case`, loops, `And`/`Or`/`Xor`/`Eqv`/`Imp`, `IIf` and an `On Error GoTo` handler add to the complexity. The parser
reads exported source files, not the code inside `.accdb`, `.xlsm` or `.docm` files.

An Access form or report layout (`.form`, `.report`, written by `SaveAsText`) counts as `rloc` only the lines that
hold logic: the expressions of controls and events and the SQL of record and row sources. The expressions add to the
complexity like VBA, the SQL like SQL, and `number_of_controls` counts the controls of its sections. The code after
`CodeBehindForm` counts as a VBA module counts, so a form whose module is also exported as `Form_<name>.cls` shows that
code in both files. A macro embedded in an event counts for the layout as a stand-alone macro counts.

An Access macro (`.macro`, written by `SaveAsText`) counts its actions and conditions as `rloc` and its comments as
`comment_lines`; `If` and `Else If`, `And`/`Or` and `IIf` in its expressions and an `OnError` that jumps to a
submacro add to the complexity, and every submacro counts as a function. A macro of Access 2010 or later is read from
the XML Access writes into the export, an older one from its action rows.

## Supported Metrics

| Metric                    | Description                                                                                                                                                                                                                |
|---------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Complexity                | Complexity of the file based on the number of paths through the code. Also includes complexity introduced by definition of functions, classes, etc. (Represents the 'cognitive load' necessary to overlook the whole file) |
| Logic Complexity          | Complexity of the file based on number of paths through the code, similar to cyclomatic complexity (only counts complexity in code, not complexity introduced by definition of functions, classes, etc.)                   |
| Comment lines             | The number of comment lines found in a file                                                                                                                                                                                |
| Number of functions       | The number of functions and methods in a file                                                                                                                                                                              |
| Lines of code (LOC)       | Lines of code including empty lines and comments                                                                                                                                                                           |
| Real lines of code (RLOC) | Number of lines that contain at least one character which is neither a whitespace nor a tabulation nor part of a comment                                                                                                   |
| Long Method               | Code smell showing the number of functions with more than 10 real lines of code (rloc)                                                                                                                                     |
| Long Parameter List       | Code smell showing the number of functions with more than 4 parameters                                                                                                                                                     |
| Excessive Comments        | Code smell showing whether a file has more than 10 comment lines                                                                                                                                                           |
| Comment Ratio             | The ratio of comment lines to real lines of code (rloc)                                                                                                                                                                    |
| Message Chains            | Code smell showing occurrences of method call chains with 4 or more consecutive calls suggesting tight coupling                                                                                                            |
| Number of stored procedures | Only in SQL files: the stored procedures the file defines with a body, on their own or in an Oracle package or type body                                                                                                     |
| Number of triggers        | Only in SQL files: the triggers the file creates, with a body or calling a function                                                                                                                                     |
| Number of views           | Only in SQL files: the views the file defines, materialized ones included, temporary ones (`TEMP VIEW`) not                                                                                                                                               |
| Number of tables          | Only in SQL files: the tables the file creates, Oracle's global temporary tables included, without the temporary tables of a session (`#name`, `TEMP`, `GLOBAL TEMP`, `PRIVATE TEMPORARY`)                                                                                                                                |

Some metrics are calculated on a per-function basis rather than per-file. Each of these metrics has max, min, mean and median values for each file.

| Metric per function     | Description                                          |
|-------------------------|------------------------------------------------------|
| Parameters per function | The number of parameters for each function           |
| Complexity per function | The complexity inside the body of a function         |
| RLOC per function       | The real lines of code inside the body of a function |

## Usage and Parameters

| Parameter                                 | Description                                                                                                                                       |
|-------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------|
| `FOLDER or FILE`                          | The project folder or code file to parse. To merge the result with an existing project piped into STDIN, pass a '-' as an additional argument     |
| `-bf, --base-file=<baseFile>`             | base cc.json file with checksums to skip unchanged files during analysis                                                                          |
| `--bypass-gitignore`                      | disable automatic .gitignore-based file exclusion (uses regex-based exclusion of common build folders)                                            |
| `-e, --exclude=<exclude>`                 | comma-separated list of regex patterns to exclude files/folders (applied in addition to .gitignore patterns)                                      |
| `-fe, --file-extensions=<fileExtensions>` | comma-separated list of file-extensions to parse only those files (default: any)                                                                  |
| `-h, --help`                              | displays this help and exits                                                                                                                      |
| `-ibf, --include-build-folders`           | include build folders (out, build, dist and target) and common resource folders (e.g. resources, node_modules or files/folders starting with '.') |
| `-nc, --not-compressed`                   | save uncompressed output File                                                                                                                     |
| `-o, --output-file=<outputFile>`          | output File (or empty for stdout)                                                                                                                 |
| `--verbose`                               | displays messages about parsed and ignored files                                                                                                  |

```
Usage: ccsh unifiedparser [-h] [--bypass-gitignore] [-ibf] [-nc] [--verbose]
                          [-bf=<baseFile>] [-o=<outputFile>]
                          [-e=<specifiedExcludePatterns>]...
                          [-fe=<fileExtensionsToAnalyse>]... FILE or FOLDER...
```

## Files that cannot be analysed

A file whose analysis fails is left out of the map. Once the analysis is over, the parser warns once per cause, with
the number of files it hit and the first five of them. It ends with an error and exit code 1, and writes no
map, when no file could be analysed at all, or when a grammar or the native tree-sitter library cannot be used.

## Examples

The Unified Parser can analyze either a single file or a project folder; here are some sample commands:

```
ccsh unifiedparser src/test/resources -o foo.cc.json
```

```
ccsh unifiedparser src/test/resources/foo.ts -o foo.cc.json
```

```
ccsh unifiedparser src/test/resources -o foo.cc.json -nc --verbose
```

```
ccsh unifiedparser src/test/resources -o foo.cc.json --include-build-folders -e=something -e=/.*\.foo
```

```
ccsh unifiedparser src/test/resources -o foo.cc.json --bypass-gitignore
```

If a project is piped into the UnifiedParser, the results and the piped project are merged.
The resulting project has the project name specified for the UnifiedParser.
```
cat pipeInput.cc.json | ccsh unifiedparser src/test/resources - -o merged.cc.json
```

## Known issues

- In ruby the 'lambda' keyword is not counted correctly for complexity and number of functions
- In C/C++/ObjectiveC the using `void` as a parameter counts as 1 for parameters per function

## Extending the UnifiedParser

This Parser is built with extensibility in mind and can be extended in two ways:

### Adding a new language

Adding a new language to the parser is done by creating a new language-specific 'collector', which inherits from the abstract class 'MetricCollector'. Such a collector requires two parameters: First, a reference to the tree-sitter implementation for the language. Second, the collector requires language-specific node types in form of a node type provider.

As the tree-sitter grammars differ by language, these node types need to be adjusted for each language. The node type provider inherits from the 'MetricNodeTypes' interface and defines which tree-sitter node types correspond to each metric (e.g., which nodes represent functions, loops, comments). Research the language's `node-types.json` from the tree-sitter grammar to identify correct node type names.

By default, it is not necessary to implement further logic in the language-specific collectors. However, if the calculation for one metric differs from the base implementation (most often when specific tree-sitter nodes would be wrongfully counted), it is possible to adjust the base implementation using code injection.

#### 1. Add tree-sitter dependency
- Add version and library entries in `analysis/gradle/libs.versions.toml`
- Add it as `runtimeOnly` in `analysis/treeSitterExcavationSite/build.gradle.kts`; only the native grammar library in the jar is used
- Name that library in `LanguageRegistry.getGrammarLibrary`
- Jars with the grammar libraries: [tree-sitter-ng](https://github.com/bonede/tree-sitter-ng)

#### 2. Add FileExtension enum entry
Add entry in `analysis/model/src/main/kotlin/de/maibornwolff/codecharta/serialization/FileExtension.kt` (sorted alphabetically)

#### 3. Create NodeTypes class
Create `YourLanguageNodeTypes.kt` in `metricnodetypes/` implementing `MetricNodeTypes`. Define tree-sitter node types for each metric. Research the language's `node-types.json` to identify correct node type names.

#### 4. Create Collector class
Create `YourLanguageCollector.kt` in `metriccollectors/`:
```kotlin
class YourLanguageCollector : MetricCollector(
    treeSitterLanguage = TreeSitterYourLanguage(),
    nodeTypeProvider = YourLanguageNodeTypes()
)
```

#### 5. Register in AvailableCollectors
Add entry to `AvailableCollectors.kt` (alphabetically)

#### 6. Add tests
Create `YourLanguageCollectorTest.kt` with comprehensive tests following Arrange-Act-Assert pattern. Test language-specific constructs and all metrics.

It is recommended to test both generic functionality as well as special cases of the language.

#### 7. Update documentation
Add language to "Supported Languages" table in this README

#### 8. Run tests
```bash
./gradlew :analysers:parsers:UnifiedParser:test
```

### Adding a new metric

Adding a new metric is done by creating a new metric specific 'calculator', which should inherit from either the 'MetricPerFileCalc' interface if the metric is calculated per file or from 'MetricPerFunctionCalc' if it is calculated per function. Calculation of metrics happens individually for each iterated treesitter-node.

After the calculation logic is implemented, adjust the 'AvailableFileMetrics' or 'AvailableFunctionMetrics' enum in the 'MetricNodeTypes' file to add the new metric and the 'MetricsToCalculatorsMap' to connect the new metric with its calculation logic.

Finally, the 'AttributeDescriptors' file needs to be adjusted to include information about the new metric and tests should be run to check if any resource files need to be updated to include the new metric.
