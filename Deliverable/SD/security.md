# ResolveIt — Dependabot & CodeQl

This document summarizes the GitHub provided security tools, their CI/CD integration, and vulnerability management policies implemented for **ResolveIt**  their.

---

## 1. Code Scanning Configuration

Static Application Security Testing is handled via **GitHub CodeQL** for Java/Kotlin (`java-kotlin`, JDK 25 / Maven) using the `security-extended` query suite:
- **CI Integration (`.github/workflows/ci.yml`):** Runs on every `push` and `pull_request` to `main` to catch vulnerabilities before merge, in a parallel separated job.
- **Scheduled Analysis (`.github/workflows/codeql-analysis.yml`):** Runs automatically every Monday night (plus manual dispatch) to detect newly added vulnerability patterns even when the codebase is unchanged.

---

## 2. Secret Scanning Setup

- **Secret Scanning:** Automatically enabled by GitHub because this is a public repository, continuously scanning commits and history for exposed credentials and tokens.
- **Push Protection:** Enabled in repository settings to proactively block pushes containing recognized secret patterns before they reach the remote repository.

---

## 3. Dependabot Configuration

Configured via `.github/dependabot.yml` and monitored via a dedicated workflow:
- **Automated Updates (`.github/dependabot.yml`):** Monitors Maven dependencies (`pom.xml` in `/`) on a `daily` schedule (limit of 10 open PRs), automatically assigned to `@samueleNacchia` and team collaborators with `deps:` commit prefixes.
- **Alert Monitoring (`.github/workflows/dependabot-alerts.yml`):** Runs on every `push` to `main` and `develop` (and manual dispatch) on a lightweight runner (`ubuntu-slim`). Because the default `GITHUB_TOKEN` cannot access the Dependabot Alerts REST endpoint, it authenticates via a scoped Fine-grained Personal Access Token (`DEPENDABOT_TOKEN` with `Dependabot alerts: Read-only` access) while revoking all default workflow permissions (`permissions: {}`).

---

## 4. Security Integration in CI/CD

Security responsibilities are split to preserve the **Principle of Least Privilege** and avoid redundant builds:
1. **Build, Test & CodeQL (`ci.yml`):** Runs on a single runner with minimal permissions (`contents: read`, `security-events: write`). CodeQL traces `mvn verify`, followed by JUnit and JaCoCo coverage reporting, and completes static analysis before uploading the `.jar` release artifact.
2. **Decoupled Alert Check (`dependabot-alerts.yml`):** Executes independently on `push` to `main` and `develop` using `permissions: {}` and the read-only `DEPENDABOT_TOKEN` secret to query open vulnerability alerts, failing the workflow (`exit 1`) if any open alerts are detected without coupling elevated token scopes to the main CI pipeline.

---

## 5. Security Policy

- **Prioritization:** `Critical` vulnerabilities are remediated within 24 hours; `High` vulnerabilities within 48 hours; `Medium` and `Low` issues are addressed in regular development cycles.
- **Dependabot PRs:** Every dependency PR triggers the full CI and CodeQL pipeline and is merged once checks pass.
- **Secrets Management:** Sensitive values and scoped tokens (such as `DEPENDABOT_TOKEN`) are stored exclusively in GitHub Encrypted Secrets. Any leaked secret is immediately revoked and rotated.

---

## 6. Security Metrics

| Tool | Critical | High | Medium | Low | Total Open |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Code Scanning (CodeQL)** | 0 | 0 | 0 | 0 | **0** |
| **Secret Scanning** | — | — | — | — | **0** |
| **Dependabot Alerts** | 0 | 0 | 0 | 0 | **0** |

- **Target Remediation Time:** Within 24 hours for `Critical` alerts and dependency updates; within 48 hours for `High` alerts.