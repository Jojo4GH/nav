# Agent guidance

## Project and build

- This is a Kotlin Multiplatform project built with the Kotlin Toolchain (KTC), not Gradle. Do not introduce Gradle files or use Gradle commands.
- Run commands from the repository root and use the checked-in `./kotlin` wrapper. Use `./kotlin --help` or `./kotlin <command> --help` when command options are unclear.
- The project and module definitions are in `project.yaml` and the modules' `module.yaml` files. Shared configuration is applied through `nav.module-template.yaml` and `detekt.module-template.yaml`; dependency versions are in `libs.versions.toml`.
- Kotlin is configured in `nav.module-template.yaml` (currently version `2.5.0`). Keep changes consistent with the existing Toolchain configuration and use its YAML/plugin mechanisms for build configuration rather than Gradle scripts.
- Common validation commands, also used in CI:
  - `./kotlin check` — run project checks and tests.
  - `./kotlin check detekt` — run the Detekt check.
  - `./kotlin build -v release` — build release artifacts.
- Tests use Kotest; follow the existing test organization, including platform-specific test source sets such as `app/test@jvm`.

## Kotlin style

- Prefer functional, declarative code: express transformations and decisions as values and small composable functions rather than coordinating state through long imperative procedures.
- Prefer `val` and immutable domain/state values. Return updated values instead of mutating shared state; use mutable collections only when they materially improve clarity or performance.
- Keep computations pure where practical. Make filesystem, process, terminal, logging, and other I/O effects explicit at the boundary, using the project's existing controller and interface patterns.
- Use Kotlin collection operations (`map`, `filter`, `fold`, `any`, `all`) and expression forms (`when`, `if`) when they make intent clearer. Avoid chains or scope functions that obscure control flow, and avoid using collection operations merely to hide side effects.
- Model domain alternatives with sealed types and data classes where appropriate; use exhaustive `when` expressions and handle nullable values explicitly instead of relying on `!!` or implicit fallbacks.
- Keep functions focused, names descriptive, and inputs/outputs explicit. Prefer straightforward code over clever abstractions or custom DSLs that do not improve readability.
- In shared multiplatform code, avoid platform-specific APIs; keep platform-dependent behavior in the appropriate platform-specific module/source set.
- Match surrounding formatting, naming, and import conventions. Detekt is configured through `config/detekt/detekt.yml`; run `./kotlin check detekt` for relevant Kotlin changes.