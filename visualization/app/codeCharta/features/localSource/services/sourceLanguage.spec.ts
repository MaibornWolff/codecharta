import { sourceLanguageOf } from "./sourceLanguage"

describe("sourceLanguageOf", () => {
    it.each([
        ["src/Main.kt", "kotlin"],
        ["build.gradle.kts", "kotlin"],
        ["src/App.java", "java"],
        ["app/view.component.ts", "typescript"],
        ["app/View.tsx", "tsx"],
        ["lib/index.mjs", "javascript"],
        ["tools/run.py", "python"],
        ["Service.cs", "csharp"],
        ["main.go", "go"],
        ["include/io.h", "c"],
        ["src/engine.cpp", "cpp"],
        ["View.m", "objectivec"],
        ["index.php", "php"],
        ["Rakefile.rake", "ruby"],
        ["App.swift", "swift"],
        ["lib.rs", "rust"],
        ["lib/creature.dart", "dart"],
        ["deploy.sh", "bash"],
        ["schema.sql", "sql"],
        ["vba/modOrders.bas", "visual-basic"],
        ["vba/clsCustomer.cls", "visual-basic"],
        ["frmMain.FRM", "visual-basic"],
        ["forms/frmOrders.form", "visual-basic"],
        ["reports/rptInvoice.report", "visual-basic"],
        ["macros/AutoExec.macro", "visual-basic"],
        ["page.html", "markup"],
        ["App.vue", "markup"],
        ["theme.scss", "scss"],
        ["config.YML", "yaml"]
    ])("should colour %s as %s", (filePath, grammar) => {
        // Act
        const answer = sourceLanguageOf(filePath)

        // Assert
        expect(answer.grammar).toBe(grammar)
    })

    it.each([
        ["src/Main.kt", "Kotlin"],
        ["Service.cs", "C#"],
        ["src/engine.hpp", "C++"],
        ["App.vue", "Vue"],
        ["lib/creature.dart", "Dart"],
        ["vba/modOrders.bas", "VBA"],
        ["frmMain.frm", "VB form"],
        ["forms/frmOrders.form", "Access form"],
        ["reports/rptInvoice.report", "Access report"],
        ["macros/AutoExec.macro", "Access macro"],
        ["src/Makefile", "Plain text"]
    ])("should name the language of %s %s", (filePath, label) => {
        // Act
        const answer = sourceLanguageOf(filePath)

        // Assert
        expect(answer.label).toBe(label)
    })

    it.each([
        ["a file of no known language", "notes.txt"],
        ["a file without an extension", "src/Makefile"],
        ["a hidden file named only by its dot", "app/.gitignore"],
        ["a folder whose name has a dot", "my.app/README"]
    ])("should leave %s plain", (_case, filePath) => {
        // Act
        const answer = sourceLanguageOf(filePath)

        // Assert
        expect(answer.grammar).toBeNull()
    })
})
