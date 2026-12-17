/// <reference types="vitest/config" />
import { defineConfig } from "vite"

export default defineConfig({
    build: {
        target: "es2022",
        lib: { entry: "src/index.ts", formats: ["es"], fileName: () => "index.js" },
        outDir: "dist",
        rolldownOptions: { output: { codeSplitting: false } }
    },
    test: {
        environment: "jsdom",
        include: ["src/**/*.spec.ts", "producer/**/*.spec.ts"],
        coverage: {
            provider: "v8",
            include: ["src/**/*.ts", "producer/**/*.mjs"],
            exclude: ["**/*.spec.ts", "src/testing/**"],
            thresholds: { statements: 80, branches: 80, functions: 80, lines: 80 }
        }
    }
})
