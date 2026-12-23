# ResolveIt — Security Analysis and Tool Integration

This document describes the external security tools integrated into the **ResolveIt** project, their role in the CI/CD pipeline, the vulnerabilities detected, and the remediation measures adopted.

The tools covered are:
- **GitGuardian** — Secret detection.
- **Snyk** — Dependency vulnerability analysis.
- **SonarQube Cloud** — Code quality and security analysis.

---

## 1. CI/CD Integration

GitGuardian, Snyk, and SonarQube Cloud are integrated into the CI/CD pipeline through the `ci.yml` configuration file.

The integration follows these principles:

- **Parallel execution:** Each tool runs in a separate CI job, allowing all three analyses to execute concurrently and reducing the overall pipeline execution time.
- **Dependency caching:** Each job reuses the dependencies already cached by the pipeline.
- **Independent analysis:** Each tool performs its analysis independently of the others.
- **Reporting:** Detected secrets, vulnerabilities, and code quality issues are reported in the CI pipeline and in the respective external tool dashboards.
- **Non-blocking execution:** Findings do not automatically stop the execution of the remaining CI jobs, even when vulnerabilities are detected.
- **Review-based decisions:** The final decision regarding whether changes can be merged is left to the reviewers and assignees.

This approach provides continuous security monitoring while maintaining flexibility in the development workflow.

---

## 2. Security Findings and Remediation

### 2.1. Secret Detection — GitGuardian

All of the secrets detected by GitGuardian are dummy credentials used in tests, particularly `jhm` and `jml`.

One noteworthy case concerns the default administrator profile credentials:

- These are dummy credentials initialized only during the first installation.
- They are intended to be changed after the initial setup.

Therefore, the detected secrets are primarily related to testing and initial system configuration rather than active production credentials.

An example of dummy test secret found is the one at /jml/dinamica/TestRacService.java :
- Secret SHA: 3c0a69ac3dc4a5bffd94288a77a13324811f85e35334fbd4c5addbfeda7c4f9f
- - 199 | updateDto.setPassword("Nu*******1!"); 
- - 200 | updateDto.setConfermaPassword("Nu*******1!"); 

### 2.2. Dependency Vulnerabilities — Snyk

Before starting the analysis, the first remediation step was updating the main direct Spring Boot dependency to the latest stable version (**4.2.1**).

After this update, Snyk reported five remaining issues, all related to transitive dependencies.

#### Initial Vulnerability Report

| Dependency | Vulnerability | Severity | Avaliable Fixed Version |
|---|---|---|---|
| `jakarta.validation-api@3.1.1` | Improper Validation of Specified Type of Input | Low | `4.0.0-M1` (not stable)|
| `jackson-databind@3.1.9` | Deserialization of Untrusted Data | Medium | `3.1.10`, `3.3.1` |
| `jackson-core@3.1.9` | Inefficient Algorithmic Complexity | Medium | `3.1.10`, `3.3.1` |
| `jaxb-core@4.0.9` | XML External Entity (XXE) Injection | High | `4.0.10` |
| `jackson-databind@3.1.9` | Inefficient Algorithmic Complexity | High | `3.1.10`, `3.3.1` |

#### Detailed Vulnerability References

**1. Improper Validation of Specified Type of Input — Low**

- Dependency: `jakarta.validation:jakarta.validation-api@3.1.1`
- [Snyk vulnerability report](https://security.snyk.io/vuln/SNYK-JAVA-JAKARTAVALIDATION-20936881)
- Introduced through:

  `spring-boot-starter-validation` → `spring-boot-validation` → `hibernate-validator` → `jakarta.validation-api`

- Fixed in: `4.0.0-M1`.

**2. Deserialization of Untrusted Data — Medium**

- Dependency: `tools.jackson.core:jackson-databind@3.1.9`
- [Snyk vulnerability report](https://security.snyk.io/vuln/SNYK-JAVA-TOOLSJACKSONCORE-24426212)
- Introduced through:

  `spring-boot-starter-web` → `spring-boot-starter-jackson` → `spring-boot-jackson` → `jackson-databind`

- Fixed in: `3.1.10` and `3.3.1`.

**3. Inefficient Algorithmic Complexity — Medium**

- Dependency: `tools.jackson.core:jackson-core@3.1.9`
- [Snyk vulnerability report](https://security.snyk.io/vuln/SNYK-JAVA-TOOLSJACKSONCORE-24426274)
- Introduced through:

  `spring-boot-starter-web` → `spring-boot-starter-jackson` → `spring-boot-jackson` → `jackson-databind` → `jackson-core`

- Fixed in: `3.1.10` and `3.3.1`.

**4. XML External Entity (XXE) Injection — High**

- Dependency: `org.glassfish.jaxb:jaxb-core@4.0.9`
- [Snyk vulnerability report](https://security.snyk.io/vuln/SNYK-JAVA-ORGGLASSFISHJAXB-20883142)
- Introduced through:

  `spring-boot-starter-data-jpa` → `spring-boot-data-jpa` → `spring-boot-hibernate` → `hibernate-core` → `jaxb-runtime` → `jaxb-core`

- Fixed in: `4.0.10`.

**5. Inefficient Algorithmic Complexity — High**

- Dependency: `tools.jackson.core:jackson-databind@3.1.9`
- [Snyk vulnerability report](https://security.snyk.io/vuln/SNYK-JAVA-TOOLSJACKSONCORE-24426172)
- Introduced through:

  `spring-boot-starter-web` → `spring-boot-starter-jackson` → `spring-boot-jackson` → `jackson-databind`

- Fixed in: `3.1.10` and `3.3.1`.

#### Snyk Initial Scan Summary

| Metric | Result |
|---|---:|
| Total security issues | 5 |
| Critical | 0 |
| High | 2 |
| Medium | 2 |
| Low | 1 |
| Ignored | 0 |
| Open | 5 |

#### Applied Remediation

All medium- and high-severity vulnerabilities were addressed by manually overriding the affected transitive dependency versions.

The following updates were applied:

| Dependency | Original Version | Updated Version |
|---|---:|---:|
| `tools.jackson.core:jackson-core` | 3.1.9 | 3.3.1 |
| `tools.jackson.core:jackson-databind` | 3.1.9 | 3.3.1 |
| `org.glassfish.jaxb:jaxb-core` | 4.0.9 | 4.0.10 |

After applying these changes:

- All tests execute successfully.
- The system works correctly with the updated dependencies.
- The dependency overrides will therefore be retained.

These overrides are intended to be temporary. Once a future Spring Boot release includes the patched dependency versions, the manual overrides will be removed if they are no longer necessary.

#### Remaining Vulnerability

The only unresolved issue is the low-severity vulnerability affecting:

`jakarta.validation:jakarta.validation-api@3.1.1`

- At the time of the analysis, no suitable stable patched version was available. 
- Only deployments on JDK releases before 24 are affected. Since our project uses JDK 25, it is a false positive. 
- The vulnerability is therefore being monitored until an appropriate stable update becomes available.

---

### 2.3. Code Quality and Security Analysis — SonarQube Cloud


Static analysis was performed using **SonarQube Cloud** to evaluate code quality, reliability, and security.

#### Analysis Summary (All open issues , Before vs. After)

| Issues Type| Open Before | Critical| High  | Medium |Low | Info |
|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Security  | `33` | `0` | `12` | `6` |`15`|`0`|
| Reliability | `68` | `0` | `0` | `68` |`0`|`0`|
| Maintainability | `33` | `0` | `0` |`28`|`5`|`0`|

| Issues Type| Open After | Critical| High  | Medium |Low |  Info |
|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| Security  | `15` | `0` | `0` | `0` |`15`|`0`|
| Reliability | `39` | `0` | `0` | `39` |`0`|`0`|
| Maintainability | `5` | `0` | `0` |`0`|`5`|`0`|

| Issues Type| Fixed | False Positive | Total Resolved |
|:-:|:-:|:-:|:-:|
| Security  |`14`| `4` |`18` |
| Reliability| `29` | `0` |`29` |
| Maintainability | `28` | `0` |`28` |

#### Key Issues Identified
The remediation effort focused on the following **High-severity issues** and **Medium-severity issues** reported by SonarQube Cloud:

- **Persistent Entity Exposed in `CategoriaController.java` - (2 High Severity Security issues) — (`Resolved`):**  
  - `CategoriaController` (`addCategoria`, `updateCategoria`) accepted the JPA `@Entity` `Categoria` directly as a `@ModelAttribute` parameter. 
  - The issue was resolved by introducing `CategoriaDTO` in `it.unisa.resolveIt.categoria.dto` and mapping it to the `Categoria` entity before calling the service layer.

- **Unpinned Dependency Commit Hash in `ci.yml` and `docker-build.yml` — (9 High Severity Security issues) — (`Resolved`):**  
  - SonarQube reported the rule *"Use full commit SHA hash for this dependency"* to prevent supply-chain risks from mutable tags or branch references.
  - The issue was resolved by adding an `actions.lock` file mapping the `pinned actions versions` used in the workflows with their `full commit SHA`

- **Make sure that no untrusted code is executed from a fork in`docker-build.yml` - (1 High Severity Security issues) — (`Resolved`):**
  - Fixed adding `github.event.workflow_run.head_repository.full_name == github.repository` in `docker-build.yml` checks

- **Remove this field injection and use constructor injection instead - (29 Medium Severity Reliability & Maintainability issues) — (`Resolved`)**
  - Fix applied in `AccountController`, `GestoreController`, `MyProfileController`, `AccountImpl`, `AutenticazioneImpl`.

- **Avoid expanding secrets in a run block in `ci.yml` — (2 Medium Severity Security issues) - (`Resolved`):**  
  - In the Snyk job, the organization name was passed as a secret in the run block
  - The issue was resolved by using the secret from the action env instead

---

## 3. Lessons Learned

Integrating GitGuardian, Snyk, and SonarQube Cloud into the development workflow highlighted the importance of adopting a proactive approach to software security.

Secret scanning is essential to prevent accidental exposure of credentials, even when they are used only for testing or development purposes. It is important to regularly monitor repositories and distinguish between harmless test credentials and secrets that could represent a real security risk.

Dependency vulnerability management is equally important, as vulnerabilities can be introduced not only by directly imported libraries but also by their transitive dependencies. This makes automated dependency analysis particularly valuable, since vulnerabilities may otherwise remain unnoticed. Keeping frameworks and libraries up to date helps reduce these risks, although manual dependency overrides may sometimes be necessary when upstream fixes are not yet available.

Another important consideration is finding the right balance between automated security checks and development workflow flexibility. Security tools should provide clear and actionable feedback without unnecessarily interrupting the development process. Leaving the final decision to reviewers allows vulnerabilities to be evaluated according to their actual impact and the context in which they occur.

Finally, integrating security analysis directly into the CI/CD pipeline makes security an ongoing part of the development lifecycle rather than a separate activity performed only before release. Detecting issues early reduces the cost and complexity of remediation and contributes to a more secure and dependable software system.

---