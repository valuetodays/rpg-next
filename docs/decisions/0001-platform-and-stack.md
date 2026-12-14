# ADR-0001: Platform and Initial Technology Stack

- Status: Accepted
- Date: 2026-12-14

## Decision
The first RPG Next release targets Windows x64 desktop only. Web, Android, iOS, Linux, and macOS are out of scope. Other platforms, if pursued, require a separate migration effort.

Initial stack:
- Java 25
- Gradle 9.9.4 with Kotlin DSL
- libGDX 1.14.2
- LWJGL3 desktop backend
- JUnit 5.13.4
- GitHub Actions on Windows runners

## Rationale
Optimize for the user's Java experience and a reliable PC game first. Do not restrict Java language features or dependencies for hypothetical portability.

## Consequences
- Use Windows-specific packaging and validation.
- Do not add GWT, TeaVM, Android, or iOS modules.
- Keep RPG domain rules separate from rendering for testability and maintainability, not as a cross-platform promise.
- Dependency versions are centralized and may be updated after compatibility testing.
