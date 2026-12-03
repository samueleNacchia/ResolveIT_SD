# JML & OpenJML Verification Report — ResolveIt

## 1. Verification Setup

We performed formal verification on the *ResolveIt* backend using **JML (Java Modeling Language)** and **OpenJML** (backed by the **Z3 5.1.0** SMT solver). Because the project targets Java 25 while OpenJML supports up to Java 21, we created two automated scripts (`jml/statica/esegui.bat` and `jml/dinamica/esegui_rac.bat`) that compile the application to Java 21 bytecode (`-Dmaven.compiler.release=21`) and extract the required Spring and Jakarta dependencies into `target/jml-lib` so OpenJML can resolve the full classpath.

## 2. Verification Scope & Architectural Decisions

Rather than attempting to annotate the entire codebase, we made a deliberate architectural decision to focus verification on the **Service layer** (`CategoriaService`, `AccountService`, `TicketService`) and the **core domain entities** (`Categoria`, `Ticket`, `Cliente`, `Operatore`).

Spring Security authentication (`AutenticazioneService`), registration flows, controllers, and repository interfaces were intentionally excluded. These components rely heavily on external framework mechanisms, HTTP sessions, and Spring Data proxy generation, which are opaque to formal solvers and would introduce artificial complexity without adding meaningful verification value. Concentrating on the Services and entities allowed us to verify the true business logic of the application cleanly.

## 3. Specifications Added

To keep the specifications clear and maintainable, we divided the contracts between domain state and business operations:

* **Entity Invariants (`public invariant`):** Stateful entities enforce data integrity throughout their lifecycle. Specifically, `Categoria` guarantees a non-negative primitive ID (`ID_C >= 0`), while `Ticket`, `Cliente`, and `Operatore` ensure their wrapper IDs are either `null` (before database persistence) or non-negative (`ID == null || ID >= 0`). Setters reject negative values with an `IllegalArgumentException`.
* **Category Management (`CategoriaService`):** Ensures that enabling, disabling, adding, or updating a category rejects null inputs, missing IDs, or duplicate names by throwing a controlled `RuntimeException` (`signals_only RuntimeException`).
* **Account Management (`AccountService`):** Guarantees that looking up a user by email always returns a valid non-null object (`ensures \result != null`), while profile updates and account removals validate inputs and fail exclusively with `RuntimeException` if the user does not exist.
* **Ticket Lifecycle (`TicketService`):** Enforces valid state transitions (`APERTO -> IN_CORSO -> RISOLTO / ANNULLATO`) when assigning, releasing, resolving, or deleting tickets. Query and creation methods ensure valid input parameters and guarantee non-null return objects or collections.

## 4. ESC Results (Static Verification)

Running static analysis (`openjml --esc --timeout 30`) via `jml\statica\esegui.bat` resulted in **0 errors, warnings, or timeouts**:

| Module | Verified Methods (Z3) | Excluded (`//@ skipesc`) | Failures |
| :--- | :---: | :---: | :---: |
| `CategoriaService` / `CategoriaImpl` | 4 | 0 | **0** |
| `AccountService` / `AccountImpl` | 4 | 0 | **0** |
| `TicketService` / `TicketImpl` | 4 | 6 | **0** |

During static verification, we resolved three main challenges:
1. **Spring Dependency Injection:** Because `@Autowired` repositories are `null` outside the Spring container, we avoided invariants on the stateless Service classes and used local `//@ assume` statements inside methods.
2. **Lambda Expressions:** Calls to `Optional.orElseThrow(...)` confused the Z3 solver; replacing them with explicit `isPresent()` checks made the control flow easy to prove.
3. **Complex Operations:** Six methods in `TicketImpl` involving file uploads (`MultipartFile`), regular expressions, stream pipelines, and an unannotated `@ManyToOne` relationship were excluded from ESC using `//@ skipesc` and delegated to runtime verification.

## 5. RAC Results (Runtime Verification)

For dynamic verification (`openjml --rac` via `jml\dinamica\esegui_rac.bat`), we built a test harness (`jml/dinamica/TestRacService.java`) using in-memory dynamic proxies to simulate database repositories and executed both normal and error scenarios:

| Module / Component | Tested Methods | Checked Clauses | Assertion Failures |
| :--- | :---: | :---: | :---: |
| `CategoriaService` / `CategoriaImpl` | 4 | `requires`, `signals_only` | **0** |
| `AccountService` / `AccountImpl` | 4 | `requires`, `ensures`, `signals_only` | **0** |
| `TicketService` / `TicketImpl` | 10 *(incl. 6 ESC-excluded)* | `requires`, `ensures`, `signals_only` | **0** |
| Domain Entities (`Categoria`, `Ticket`, `Cliente`, `Operatore`) | Constructors & Setters | `public invariant` | **0** |

Initially, instrumenting the `*Impl.java` classes directly triggered an OpenJML compiler crash (`MISMATCHED BLOCKS-CBX`) caused by Spring Data generics. Instrumenting the `*Service` interfaces instead solved the problem, allowing contracts to be inherited and checked smoothly at runtime.

## 6. Verification Success & Lessons Learned

* **Verification Success:** All defined specifications passed with **0 failures**—4 entity invariants and 12 core Service methods were mathematically proven with ESC, and all **18 Service methods** plus entity invariants were validated at runtime with RAC.
* **Lessons Learned:** We learned that JML works best in a Spring Boot project when stateful invariants are kept strictly on domain entities, while stateless Services focus on clean input/output contracts. Combining static proofs (ESC) for core logic with runtime checks (RAC) for I/O and stream operations provides complete, practical coverage without compromising application architecture.