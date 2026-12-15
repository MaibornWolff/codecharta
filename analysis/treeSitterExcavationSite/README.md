# TreeSitter ExcavationSite

A Kotlin library for calculating code metrics and extracting text from source code using [TreeSitter](https://tree-sitter.github.io/tree-sitter/).

## Features

- **Code Metrics**: Complexity, lines of code, comment lines, function counts, code smells, per-function aggregations
- **Text Extraction**: Identifiers, comments, and string literals with context
- **25 Languages and Frameworks**: Java, Kotlin, TypeScript, TSX, JavaScript, Python, Go, PHP, Ruby, Swift, Bash, C#, C++, C, Objective-C, Vue, Delphi, Rust, Dart, Angular templates, SQL, VBA, VB6, Access form and report layouts, Access macros
- **Zero External Dependencies**: Only the native tree-sitter libraries are required, loaded through Java's foreign function API

## Requirements

- Java 22 or higher

## Installation

A module of the CodeCharta analysis build, not a published artifact. Depend on it from another module of
that build:

```kotlin
// build.gradle.kts
dependencies {
    implementation(project(":treeSitterExcavationSite"))
}
```

## Quick Start

### Code Metrics

```kotlin
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterMetrics
import de.maibornwolff.treesitter.excavationsite.api.Language

val code = """
    fun example(x: Int): Int {
        return if (x > 0) x else -x
    }
""".trimIndent()

val result = TreeSitterMetrics.parse(code, Language.KOTLIN)

println(result.complexity)        // Total complexity
println(result.logicComplexity)   // Control flow complexity
println(result.linesOfCode)       // Total lines
println(result.realLinesOfCode)   // Non-empty, non-comment lines
println(result.commentLines)      // Comment lines
println(result.numberOfFunctions) // Function count
println(result.messageChains)     // Method chains (4+ calls)
println(result.longMethod)        // Functions exceeding length threshold
println(result.longParameterList) // Functions with many parameters
println(result.excessiveComments) // Excessive comment indicators
println(result.commentRatio)      // Comment to code ratio

// Per-function metrics
println(result.perFunctionMetrics["max_complexity_per_function"])
println(result.perFunctionMetrics["mean_parameters_per_function"])
```

### Text Extraction

```kotlin
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterExtraction
import de.maibornwolff.treesitter.excavationsite.api.Language

val code = """
    // Calculate sum of two numbers
    fun add(a: Int, b: Int): Int {
        return a + b
    }
""".trimIndent()

val result = TreeSitterExtraction.extract(code, Language.KOTLIN)

println(result.identifiers)  // [add, a, b]
println(result.comments)     // [Calculate sum of two numbers]
println(result.strings)      // []
println(result.texts)        // [], the text a user reads in a template

// All items with context
result.extractedTexts.forEach { item ->
    println("${item.context}: ${item.text}")
}
```

### Dependency Analysis

```kotlin
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import de.maibornwolff.treesitter.excavationsite.api.Language

val code = """
    package com.example;

    import java.util.List;

    public class UserService {
        private List<String> names;
    }
""".trimIndent()

val result = TreeSitterDependencies.analyze(code, Language.JAVA)

println(result.packagePath)   // [com, example]
println(result.imports)       // [ImportDeclaration(path=[java, util, List], isWildcard=false, namespacePath=[], kind=STANDARD)]
println(result.declarations)  // [Declaration(name=UserService, type=CLASS, usedTypes=[...])]

// Check language support
println(TreeSitterDependencies.isDependencyAnalysisSupported(Language.JAVA))   // true
println(TreeSitterDependencies.getSupportedLanguages())                        // [JAVA, KOTLIN, TYPESCRIPT, TSX, JAVASCRIPT, PYTHON, GO, PHP, CSHARP, CPP, VUE, DELPHI, RUST, ANGULAR, SQL]
```

## Supported Languages and Frameworks

| Language | Extension(s) | Metrics | Extraction | Dependencies |
|----------|-------------|---------|------------|--------------|
| Java | `.java` | Stable | Stable | Experimental |
| Kotlin | `.kt`, `.kts` | Stable | Stable | Experimental |
| TypeScript | `.ts`, `.tsx` | Stable | Stable | Experimental |
| JavaScript | `.js`, `.jsx`, `.mjs`, `.cjs` | Stable | Stable | Experimental |
| Python | `.py` | Stable | Stable | Experimental |
| Go | `.go` | Stable | Stable | Experimental |
| PHP | `.php` | Stable | Stable | Experimental |
| Ruby | `.rb` | Stable | Stable | — |
| Swift | `.swift` | Stable | Stable | Experimental |
| Bash | `.sh`, `.bash` | Stable | Stable | — |
| C# | `.cs` | Stable | Stable | Experimental |
| C++ | `.cpp`, `.cc`, `.cxx`, `.hpp`, `.hxx`, `.h` | Stable | Stable | Experimental |
| C | `.c` | Stable | Stable | — |
| Objective-C | `.m`, `.mm` | Stable | Stable | — |
| Vue | `.vue` | Stable | Stable | Experimental |
| Delphi | `.pas`, `.dpr` | Stable | Stable | Experimental |
| Rust | `.rs` | Stable | Stable | Experimental |
| Dart | `.dart` | Experimental | Experimental | Experimental |
| Angular templates (and plain HTML) | `.html` | Experimental | Experimental | Experimental |
| SQL (ANSI, T-SQL, PL/SQL, PL/pgSQL, MySQL) | `.sql`, `.pks`, `.pkb`, `.pls` | Experimental | Experimental | Experimental |
| VBA (Access, Excel, Word modules and classes) | `.bas`, `.cls` | Experimental | Experimental | — |
| VB6 forms | `.frm` | Experimental | Experimental | — |
| Access form and report layouts (`SaveAsText`) | `.form`, `.report` | Experimental | Experimental | — |
| Access macros (`SaveAsText`) | `.macro` | Experimental | Experimental | — |

SQL is parsed with CodeCharta's own island grammar, one grammar for all dialects, bundled as
`libs/tree-sitter-sql-island-*.jar`; its sources are kept outside this repository.

VBA and VB6 use the `vba` and `vb6` grammars of [tree-sitter-vba](https://github.com/harumiWeb/tree-sitter-vba),
which share one grammar core and so one language definition. They parse exported source files, not code inside
`.accdb`, `.xlsm` or `.docm` files.

## Available Metrics

### File-Level Metrics

| Metric | Description |
|--------|-------------|
| `complexity` | Total cyclomatic complexity (logic + function) |
| `logic_complexity` | Control flow complexity (if, for, while, etc.) |
| `loc` | Total lines including blanks |
| `rloc` | Real lines of code (non-blank, non-comment) |
| `comment_lines` | Lines containing comments |
| `number_of_functions` | Function/method count |
| `message_chains` | Method chains with 4+ calls |
| `long_method` | Functions exceeding length threshold |
| `long_parameter_list` | Functions with excessive parameters |
| `excessive_comments` | Files with excessive commenting |
| `comment_ratio` | Comments to code ratio |
| `number_of_stored_procedures` | SQL only: stored procedures the file defines |
| `number_of_triggers` | SQL only: triggers the file creates |
| `number_of_views` | SQL only: views the file defines, without temporary ones |
| `number_of_tables` | SQL only: tables the file creates, without the temporary tables of a session |
| `number_of_controls` | Access layouts only: controls on the sections of a form or report |

### Per-Function Metrics

Aggregations (max, min, mean, median) for:
- `complexity_per_function`
- `parameters_per_function`
- `rloc_per_function`

## Development

Run from `analysis/`:

```bash
# Build
./gradlew :treeSitterExcavationSite:build

# Run tests
./gradlew :treeSitterExcavationSite:test

# Run specific tests
./gradlew :treeSitterExcavationSite:test --tests "JavaMetricsTest"
./gradlew :treeSitterExcavationSite:test --tests "*ExtractionTest"

# Code style
./gradlew :treeSitterExcavationSite:ktlintCheck
./gradlew :treeSitterExcavationSite:ktlintFormat
```

## Project Structure

```
src/main/kotlin/de/maibornwolff/treesitter/excavationsite/
├── api/                           # Public API (TreeSitterMetrics, TreeSitterExtraction, TreeSitterDependencies)
├── integration/                   # Feature integration (vertical slice architecture)
│   ├── metrics/                   # Metrics feature
│   │   ├── domain/                # Feature-specific models
│   │   ├── ports/                 # Interfaces (MetricNodeTypes)
│   │   ├── adapters/              # Language definition adapters
│   │   └── calculators/           # Individual metric calculators
│   ├── extraction/                # Extraction feature
│   │   ├── ports/                 # Interfaces (ExtractionNodeTypes)
│   │   ├── adapters/              # Language definition adapters
│   │   └── extractors/common/     # Shared extractors
│   └── dependencies/              # Dependencies feature (facade and collector, no ports or adapters)
├── languages/                     # Language definitions (22 languages and frameworks)
│   └── <lang>/                    # Per-language directory
│       ├── *Definition.kt         # Combines metric and extraction mappings
│       ├── *MetricMapping.kt      # Metric node mappings
│       ├── *ExtractionMapping.kt  # Extraction node mappings
│       └── extractors/            # Language-specific extractors
└── shared/                        # Cross-cutting concerns
    ├── domain/                    # Core types (Metric, Extract, SyntaxNode, TreeTraversal, etc.)
    └── infrastructure/
        ├── ffm/                   # FFM binding to tree-sitter (metrics, text and dependency extraction)
        └── walker/                # Node type matching for metrics
```

## License

BSD-3-Clause

The grammars bundled in `libs/` and the tree-sitter core keep their own licenses, which lie in
`src/main/resources/lib/` and so ship inside ccsh. A jar added to `libs/` brings its license there as well.
