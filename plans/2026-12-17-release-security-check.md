---
name: Security check before the release
state: complete
version: 1
---

## Goal

Before releasing analysis and visualization, scan the code with Semgrep, audit the dependencies of both parts and take
newer versions that carry no critical advisory: in-range patch/minor everywhere, a major only where it clears a high or
critical advisory, and only versions at least 7 days old (published on or before 2026-12-10).

## Tasks

### 1. Semgrep
- Fresh SAST scan (`p/default`, metrics off); compare with `codecharta.semgrep.result.json` and the dismissals in
  `plans/2026-12-03-semgrep-findings.md`
- Fix new findings that pose a real risk; list the dismissed ones with a reason

### 2. Visualization and the other npm lockfiles
- `npm audit` before and after; npm >= 11.10 (Node 24 in Docker) so `min-release-age` applies
- `npm update --package-lock-only` within the ranges; a major only for a high/critical advisory
- `auditLockfileDiff.mjs` on the result; list added packages for the PR

### 3. Analysis
- Check the resolved dependency tree (runtime, test and build classpaths) against OSV
- Newer versions in `libs.versions.toml` and the Gradle wrapper, at least 7 days old, without critical advisories

### 4. Verify
- The checks from CLAUDE.md for both parts

## Steps

- [x] Complete Task 1: Semgrep
- [x] Complete Task 2: Visualization and the other npm lockfiles
- [x] Complete Task 3: Analysis
- [x] Complete Task 4: Verify

## Notes

- The uncommitted `visualization/package-lock.json` change found at the start (jest moved back from 30.5 to 30.4) was
  discarded; the lockfile is regenerated from HEAD
- Semgrep Supply Chain rules (`ssc-*` in the old result) need a Semgrep login; `npm audit` and OSV cover them here
- semgrep.dev is blocked in the container, so the scan ran the open rules of github.com/semgrep/semgrep-rules for the
  languages in the repo. New and real: the error dialog for a broken file put file names and node names from the file
  into `[innerHTML]` unescaped (Angular's sanitizer stops scripts, not links or markup) — now escaped. Tooltips already
  escape. The rest repeats the dismissals of 2026-12-03 or sits in untracked `plugins/`, samples and dev scripts
- npm audit, visualization: 3 critical (vite dev server, @angular/build, cross-spawn) and 1 high (tar) → 0; tar 7 has no
  fix and came only through cyclonedx-npm 6, so cyclonedx-npm goes to 7. 23 moderate stay, all dev tooling: jest 30.5's
  coverage chain (the fix is a downgrade to 30.4), bestzip 2 (fix is a major), typescript-json-schema (no fix)
- npm audit, node-wrapper: cross-spawn critical → 0; root: 1 moderate → 0; gh-pages: 7 → 6 moderate, astro's fix is a
  downgrade
- All 629 changed npm packages were published before the cutoff; `auditLockfileDiff.mjs` passes
- Analysis: OSV finds nothing in the shipped runtime classpath. Accepted as before: Jetty 11 and handlebars 4.3 under
  WireMock (test only; Jetty 11 has no public fix after 11.0.26) and logback 1.3.14 inside ktlint
- Analysis updates: Kotlin 2.5.0, kotlin-logging 8.0.7, commons-lang3 3.22.0, kotlinx-serialization 1.13.0, mockk
  1.14.13, Jackson 2.23.0, Guava 33.8.0, httpclient5 5.6.6 with httpcore5 5.4.4 (the version it declares), CycloneDX
  plugin 3.6.1, Sonar plugin 7.6.0, Gradle 9.9.4 (wrapper jar checked against its published SHA-256)
- Not taken: ktlint plugin 15 and cryptohash 2 (majors, no advisory), kotter 1.3/1.4 (dialog tests hang), handlebars
  4.5+ (breaks WireMock 3); too new: json 20261213, wiremock 3.13.3, httpclient5 5.7, jackson 2.23.1
- Kotlin 2.5 reports unused return values; `treeSitterExcavationSite` builds with `-Werror`. Fixed without `val _ =`,
  which the ktlint engine of plugin 14.2 misreads as a backing property
- Run: visualization `npm test`, `lint`, `tsc`, `build`, `sbom` (Node 24, npm 11, node_modules in a Docker volume);
  analysis `ktlintCheck test integrationTest installDist`; both gates; `format:check` (only untracked files fail);
  gh-pages build. Not run: e2e
