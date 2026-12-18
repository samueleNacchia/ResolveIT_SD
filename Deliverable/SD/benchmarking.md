# Performance Analysis & Benchmarking

This report documents the microbenchmarking analysis conducted on the business logic layer of **ResolveIT_SD** (Java 25, Spring Boot) using **JMH 1.37-extended** integrated with the **AMBER** dynamic warm-up halting framework.

---

## 1. Benchmarked Methods

The benchmarking suite (`it.unisa.resolveIt.benchmarks.TicketServiceBenchmark`) isolates and evaluates the two core service methods of `TicketImpl`:

1. **`TicketImpl.addTicket(TicketDTO, Cliente)`**: handles domain validation (including regex checks on input fields), constructs the `Ticket` entity, processes a 256 KiB in-memory `MultipartFile` attachment, and delegates persistence to the repository layer.
2. **`TicketImpl.getTicketUtente(Utente)`**: retrieves the ticket list associated with a specific user (`Cliente`) and maps each domain entity into a `TicketDTO` via a Java Stream pipeline (`stream().map(...).toList()`).

---

## 2. Rationale for Method Selection

These two methods were selected because they represent the primary read and write execution paths of the ticketing workflow and exercise distinct computational patterns in the JVM:

- **Write Path & Input Processing (`addTicket`)**: Every ticket creation request passes through this method. Benchmarking it quantifies the baseline CPU cost of regex validation, object instantiation, and attachment handling on the hot path, isolated from network or disk I/O latency.
- **Read Path & Stress-Load DTO Mapping (`getTicketUtente`)**: This method returns all tickets belonging to a user without pagination. To evaluate its behavior under sustained memory and CPU pressure, the benchmark simulates a worst-case stress scenario with **$N = 5,000$ tickets** assigned to a single user. Testing at this scale amortizes fixed Java Stream initialization overhead and exposes Garbage Collection (Young GC) and CPU cache pressure during high-volume `TicketDTO` allocation.

---

## 3. Warm-up and Measurement Configuration

To eliminate database and Spring context overhead while accurately measuring pure business logic, `TicketImpl` was wired to an in-memory dynamic proxy repository.

- **Execution Mode & Metrics**: Average execution time (`Mode.AverageTime`), measured in microseconds per operation (`µs/op`), single-threaded (`@Threads(1)`), with JMH `Blackhole` consumption to prevent dead-code elimination.
- **JVM Isolation**: `@Fork(2)` (two independent HotSpot JVM 25 processes per benchmark to account for run-to-run JIT compilation variance).
- **Dynamic Warm-up (`AMBER`)**: Controlled via `@DynamicHalt(model = "rocket")` connected to the containerized JPT service (`localhost:5001`). Instead of relying on a fixed static warm-up, the `rocket` time-series classifier monitors iteration times in real time and halts warm-up automatically once steady-state JIT compilation is detected.
- **Measurement Phase**: `50` measurement iterations per fork (`100` total samples per method), with `1 s` duration per iteration (`@Measurement(iterations = 50, time = 1, timeUnit = TimeUnit.SECONDS)`).

The benchmarks at `src/jmh/java/it/unisa/resolveIt/benchmarks/` have been generated using JU2JMH (starting from the core component tests of the application).
Before running the benchmarks with JMH and AMBER, execute `jmh/jmh-amber-setup.bat` to download and install the `1.37-extended` dependency into the `libs/` folder and local Maven repository.
To compile and run the benchmark suite (using the dedicated Maven profile `-Pjmh`), use the `jmh/jmh-amber-run.bat` script.
A local AMBER model container running on port `5001` is required to execute the benchmarks.

Raw JSON outputs and console execution logs are archived in `../../jmh/benchmark-results` (`results_rocket.json` and `log_rocket.txt`).

---

## 4. Performance Results and Analysis

| Method | Mode | Samples (`Cnt`) | Mean Score | 99.9% CI Error | Min / Max (`µs/op`) | Std. Dev (`stdev`) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **`addTicket`** | `avgt` | 100 | **0.886 µs/op** | ± 0.013 µs/op (± 1.47%) | 0.812 / 1.195 | 0.053 µs/op |
| **`getTicketUtente`** | `avgt` | 100 | **95.914 µs/op** | ± 1.345 µs/op (± 1.40%) | 89.610 / 130.855 | 5.695 µs/op |

### Percentile Distribution (`µs/op`)

| Method | `p50` (Median) | `p90` | `p95` | `p99` | `p99.9` |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **`addTicket`** | 0.880 | 0.929 | 0.960 | 1.164 | 1.195 |
| **`getTicketUtente`** | 95.304 | 101.361 | 105.478 | 130.276 | 130.855 |

### Key Findings

- **Sub-microsecond Ticket Creation**: `addTicket` executes in **0.886 µs/op** (~1.13 million ops/s) with minimal dispersion (`stdev = 0.053 µs/op`, 99.9% CI `[0.874, 0.899]`). Input validation and entity construction introduce negligible CPU overhead.
- **Linear Scalability on Bulk Retrieval**: Under the 5,000-ticket single-user stress load, `getTicketUtente` completes in **95.914 µs/op** (~10,426 ops/s, or **~19.2 ns per mapped DTO**). Tail latency spikes at `p99` (~130.3 µs/op) align with minor Young GC pauses triggered by rapid allocation of 5,000 `TicketDTO` instances per invocation, confirming that the service layer does not represent an application bottleneck.

---

## 5. Performance Improvements Made

- **Benchmark Isolation & In-Memory State Pre-allocation**: Decoupled `TicketImpl` from JDBC/Hibernate I/O using a lightweight in-memory repository proxy and pre-populated the 5,000-ticket dataset inside `@Setup(Level.Trial)` so benchmark measurements capture pure service-layer execution without setup distortion.
- **No Architectural Code Refactoring Required**: Because both hot paths demonstrated sub-millisecond latency even under stress conditions (`0.886 µs` for writes and `< 0.1 ms` for 5,000-item reads) with tight confidence intervals (`< 1.5%`), invasive optimizations on `TicketImpl` were unnecessary; future scalability efforts should focus on database query indexing and HTTP response pagination rather than service-layer logic.