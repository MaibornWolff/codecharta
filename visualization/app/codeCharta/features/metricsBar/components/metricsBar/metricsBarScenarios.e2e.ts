import { expect, test } from "@playwright/test"
import { clearIndexedDB, collapseExplorer, goto } from "../../../../../playwright.helper"
import { ScenariosPageObject } from "../../../scenarios/e2e/scenarios.po"
import { MetricsBarPageObject } from "./metricsBar.po"

test.describe("MetricsBar scenarios", () => {
    test.beforeEach(async ({ page }) => {
        await goto(page)
    })

    test.afterEach(async ({ page }) => {
        await clearIndexedDB(page)
    })

    test("should apply the settings a scenario carries", async ({ page }) => {
        const scenarios = new ScenariosPageObject(page)
        const metricsBar = new MetricsBarPageObject(page)
        await collapseExplorer(page)

        await metricsBar.openAreaMetricSelect()
        await metricsBar.selectAreaMetricOption("sonar_complexity")
        expect(await metricsBar.getSelectedAreaMetricName()).toBe("sonar_complexity")

        await scenarios.openScenarioList()
        await scenarios.clickScenarioByName("Real Lines of Code")
        await scenarios.applyScenario()

        await expect(metricsBar.selectedAreaMetricName()).toHaveText("rloc")
    })

    test("should apply everything a scenario holds from the apply-all button", async ({ page }) => {
        const scenarios = new ScenariosPageObject(page)
        const metricsBar = new MetricsBarPageObject(page)
        await collapseExplorer(page)

        await metricsBar.openAreaMetricSelect()
        await metricsBar.selectAreaMetricOption("sonar_complexity")

        await scenarios.openScenarioList()
        await scenarios.clickScenarioByName("Real Lines of Code")
        await expect(scenarios.applySelectedButton()).toContainText("Apply 7 settings")
        await scenarios.applyWholeScenario()

        await expect(metricsBar.selectedAreaMetricName()).toHaveText("rloc")
    })
})
