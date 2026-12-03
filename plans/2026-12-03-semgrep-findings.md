---
name: Fix the Semgrep findings that matter
state: progress
version: 1
---

## Goal

Fix the findings from `codecharta.semgrep.result.json` that pose a real risk, and harden the supply chain
where the scan asked for it. Findings in dev-only code, samples and unreachable paths stay as they are.

## Tasks

### 1. XXE in the CoverageImporter
- `ImporterStrategy.parseXML` still resolves external entities declared in the internal subset
- Disable external general and parameter entities, enable secure processing; JaCoCo's DOCTYPE must keep parsing
- Test: a report whose entity points at a local file does not leak its content

### 2. Pin every GitHub Action to a commit SHA
- `uses: owner/action@<sha> # vX.Y.Z` so Renovate keeps updating the pins

### 3. Pass `${{ }}` values to `run:` steps through `env:`
- release-analysis, release-visualization, unpublish-release, prepare-release

### 4. Pin Node to a release with the Brotli fix
- `visualization/.node-version` and `mise.toml` to 24.22.1

### 5. Raise the minimum release age to 7 days
- Both `.npmrc` files and `renovate.json`

### 6. Update the lockfiles
- visualization, gh-pages, analysis/node-wrapper, root; with npm >= 11.10 so the release age applies
- Audit the diff; list added packages for the PR description

## Steps

- [ ] Complete Task 1: XXE in the CoverageImporter
- [ ] Complete Task 2: Pin every GitHub Action to a commit SHA
- [ ] Complete Task 3: Pass `${{ }}` values through `env:`
- [ ] Complete Task 4: Pin Node
- [ ] Complete Task 5: Minimum release age 7 days
- [ ] Complete Task 6: Update the lockfiles
- [ ] Run the checks from CLAUDE.md

## Notes

- Dismissed: nginx HTTP/2 (default config has no `http2`), MD5 (checksum), prototype pollution (fixed keys),
  `sourceRows` escaping (element content only), non-literal RegExp (trusted input/tests), `cli.js`
  (`__dirname`), AJV `allErrors` (user's own file), docker-compose (local dev), Go `math/rand` (sample)
