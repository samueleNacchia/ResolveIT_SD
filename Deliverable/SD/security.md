# ResolveIt — Security Strategy & Policy 

This document summarizes the security tools, CI/CD integration, and vulnerability management policies implemented for **ResolveIt**.

---

## 1. Code Scanning Configuration

Static Application Security Testing is handled via **GitHub CodeQL** for Java (JDK 25 / Maven) using the `security-and-quality` query suite:
- **CI Integration (`.github/workflows/ci.yml`):** Runs on every `push` and `pull_request` to `main` to catch vulnerabilities before merge.
- **Scheduled Analysis (`.github/workflows/codeql-analysis.yml`):** Runs automatically every Monday night (plus manual dispatch) to detect newly added vulnerability patterns even when the codebase is unchanged.

---

## 2. Secret Scanning Setup

- **Secret Scanning:** Automatically enabled by GitHub because this is a public repository, continuously scanning commits and history for exposed credentials and tokens.
- **Push Protection:** Enabled in repository settings to proactively block pushes containing recognized secret patterns before they reach the remote repository.

---

## 3. Dependabot Configuration

Configured via `.github/dependabot.yml`:
- **Scope & Schedule:** Monitors Maven dependencies (`pom.xml` in `/`) on a `daily` schedule, with a limit of 10 open pull requests.
- **Ownership:** Pull requests are automatically assigned to and reviewed by `@samueleNacchia` and team collaborators with `deps:` commit prefixes.

---

## 4. Security Integration in CI/CD

Security checks run inside the main CI workflow (`ResolveIt CI Workflow`) on a single runner to avoid redundant builds:
1. **Build & Test:** CodeQL traces the `mvn verify` build and integration tests, followed by JUnit and JaCoCo coverage reporting.
2. **Security Checks:** Executes CodeQL static analysis and queries open Dependabot alerts via the GitHub API.
3. **Non-Blocking Dependabot Policy:** Open Dependabot alerts are logged without failing the build (`exit 1` omitted) to avoid a deadlock that would prevent security update PRs from passing CI and being merged.
4. **Release Gate:** The `Upload JAR artifact` step runs only if all functional tests and CodeQL checks succeed.

---

## 5. Security Policy

- **Prioritization:** `Critical` and `High` vulnerabilities are fixed within 24–48 hours; `Medium` and `Low` issues are addressed in regular development cycles.
- **Dependabot PRs:** Every dependency PR triggers the full CI and CodeQL pipeline and is merged once checks pass.
- **Secrets Management:** Sensitive values are stored exclusively in GitHub Encrypted Secrets. Any leaked secret is immediately revoked and rotated.

---

## 6. Security Metrics

| Tool | Critical | High | Medium | Low | Total Open |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Code Scanning (CodeQL)** | 0 | 0 | 0 | 0 | **0** |
| **Secret Scanning** | — | — | — | — | **0** |
| **Dependabot Alerts** | 0 | 0 | 0 | 0 | **0** |

- **Target Remediation Time:** Within 24 hours for dependency updates and critical security alerts.