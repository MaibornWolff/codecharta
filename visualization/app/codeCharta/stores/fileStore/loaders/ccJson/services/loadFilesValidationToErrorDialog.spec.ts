import { CCFileValidationResult } from "../util/fileValidator"
import { loadFilesValidationToErrorDialog } from "./loadFilesValidationToErrorDialog"

describe("loadFilesValidationToErrorDialog", () => {
    it("should parse file validation result to error dialog data", () => {
        // Arrange
        const fileValidationResults: CCFileValidationResult[] = [
            { fileName: "file_1", errors: ["Error"], warnings: [] },
            { fileName: "file_2", errors: [], warnings: ["Warning"] }
        ]

        // Act
        const data = loadFilesValidationToErrorDialog(fileValidationResults)

        // Assert
        expect(data.title).toBe("Something is wrong with the loaded file(s)")
        expect(data.message).toBe(
            '<h2>Errors</h2><p><strong>file_1:</strong> <p><i class="fa fa-exclamation-circle"></i> Error</p></p><h2>Warnings</h2><p><strong>file_2:</strong> <p><i class="fa fa-exclamation-triangle"></i> Warning</p></p>'
        )
    })

    it("should show file names and messages from a loaded file as text, not as markup", () => {
        // Arrange
        const fileValidationResults: CCFileValidationResult[] = [
            { fileName: '<a href="https://example.com">x</a>.cc.json', errors: ["Found duplicate id: <img src=x>"], warnings: [] }
        ]

        // Act
        const data = loadFilesValidationToErrorDialog(fileValidationResults)

        // Assert
        expect(data.message).toBe(
            '<h2>Errors</h2><p><strong>&lt;a href=&quot;https://example.com&quot;&gt;x&lt;/a&gt;.cc.json:</strong> <p><i class="fa fa-exclamation-circle"></i> Found duplicate id: &lt;img src=x&gt;</p></p>'
        )
    })
})
