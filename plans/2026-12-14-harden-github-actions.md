---
name: Harden and speed up GitHub Actions
state: complete
version: 2
---

## Goal

Reduce what a compromised dependency or action can reach in CI, and cut PR wall time, without changing what the workflows produce.

## Tasks

### 1. Token scope
- Read-only `permissions` at the top of every workflow, write only on the jobs that push with the job token
- `persist-credentials: false` on every checkout whose job does not `git push`

### 2. Pinning
- Pin Bun in the release workflows, `npm ci` instead of `npm install` in the license scan

### 3. Speed
- Gradle cache in the analysis tests and the native matrix
- Cancel superseded PR runs, job timeouts, no `--no-cache` in the Docker test, npm cache for packaging

## Steps

- [x] Complete Task 1: Token scope
- [x] Complete Task 2: Pinning
- [x] Complete Task 3: Speed
- [x] Make the macOS arm64 native job optional (job and Merge Gatekeeper) while GitHub has too few of those runners

## Notes

- Not in this change: GitHub Environments for the publishing secrets, the repo default token permission, replacing the deprecated Sonar action (needs a pinned SHA), the release retagging `:staging`, E2E sharding
- Verified with actionlint (no findings before or after) and `npm run format:check`
