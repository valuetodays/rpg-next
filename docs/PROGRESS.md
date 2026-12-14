# RPG Next Progress

Updated: 2026-12-14

## Current phase
Initial engineering scaffold committed. Build and runtime verification have not yet been executed.

## Completed
- Private GitHub repository created.
- Notes design baseline and RES-01–14 research documents copied into this repository.
- AI engineering instructions added.
- Gradle multi-module scaffold: engine-core, engine-gdx, launcher-desktop.
- Java 25 / Gradle 9.9.4 / libGDX 1.14.2 dependency baseline configured.
- V01 prototype added: resizable LWJGL3 window, generated checker texture, FPS and frame-delta display.
- Windows CI workflow added.

## V01 acceptance
1. Gradle clean/test/build succeeds with JDK 25.
2. Desktop launcher starts a 1280×720 resizable window.
3. Window can be moved and resized normally.
4. Generated tile texture renders correctly.
5. FPS and frame delta are visible and update.
6. Closing the window exits cleanly.
7. Core tests run without opening a graphics window.

## Not yet verified
- Dependency resolution and compilation.
- JUnit execution.
- LWJGL native startup on the user's Windows machine.
- FPS, resize, and visual behavior.
- Resource disposal and shutdown.
- GitHub Actions CI result.

## Next
Run the first Windows build and collect exact console output. Fix dependency or runtime issues before adding game systems.
