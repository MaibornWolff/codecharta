import type { CodeChartaPlugin } from "@codecharta/plugin-api"
import { todosView } from "./todosView.ts"

const plugin: CodeChartaPlugin = { views: [todosView] }

export default plugin
