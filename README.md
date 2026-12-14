# RPG Next

AI-driven 2D RPG engine and game development experiment.

**Target:** Windows x64 desktop only. **Stack:** Java 25, Gradle 9.9.4, libGDX 1.14.2, LWJGL3.

## Modules
- engine-core: platform-independent RPG domain and rules; no libGDX dependency.
- engine-gdx: rendering/runtime integration.
- launcher-desktop: LWJGL3 desktop entry point.
- docs: design decisions, research, and progress.

## Requirements
- JDK 25
- Gradle 9.9.4 (Gradle Wrapper will be added after initial bootstrap)

Build and test: `gradle clean test build`

Run desktop prototype: `gradle :launcher-desktop:run`

The V01 prototype opens a resizable window, draws a generated checker texture, and displays FPS/frame delta. It is a technical smoke test, not game content.

See [design baseline](docs/design/README.md), [research index](docs/research/README.md), and [progress](docs/PROGRESS.md).
