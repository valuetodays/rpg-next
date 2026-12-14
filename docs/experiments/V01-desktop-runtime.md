# V01 — Desktop runtime smoke test

Date: 2026-12-14

## Environment and evidence
Windows x64, UCRT64 terminal, Temurin 25.0.5.1, Gradle Wrapper configured for 9.9.4, libGDX configured for 1.14.2. Runtime logs identify LWJGL 3.3.3 and gdx-jnigen-loader 2.5.2. Exact local Git HEAD and Windows build were not supplied.

Commands executed by user:
- ./gradlew clean test build — BUILD SUCCESSFUL in 14s; 15 tasks, 11 executed, 4 up-to-date.
- ./gradlew :launcher-desktop:run — BUILD SUCCESSFUL in 1m 35s; 6 tasks, 1 executed, 5 up-to-date.

Initial CI failed because JUnit Platform launcher was absent; fix f1dfb99ad27fb100bbef3123f60b2514e29ce3ef passed CI. Wrapper and mirror checksum were subsequently configured. Local build success alone does not prove a fresh distribution download/checksum verification.

## Acceptance
| Criterion | Result |
|---|---|
| Build and basic headless JUnit test | PASS |
| Desktop startup and texture/font rendering | PASS |
| FPS and frame delta displayed | PASS |
| Window resize/maximize operation | PASS |
| Correct rendering after resize | FAIL |
| Normal process exit | PASS |

Initial screenshot: FPS 7876, frame delta 0.170 ms (instantaneous reading, not a benchmark). VSync disabled and foreground FPS unlimited. Smaller window: texture covers only lower-left area, text shrinks. Maximized window: texture fills screen but text disappears. Likely cause: SpriteBatch projection remains at initial dimensions while drawing uses current window dimensions. V02 must verify the correction. No claim of GPU resource leak testing or sustained performance.

## Runtime compatibility warnings
- System.load restricted native access from SharedLibraryLoader: explicit native-access permission is a candidate mitigation.
- sun.misc.Unsafe.objectFieldOffset terminal deprecation from LWJGL MemoryUtil.
- LWJGL ThreadLocalUtil: Unsupported JNI version detected, this may result in a crash.
No crash observed in this run. Java 25 remains the target; investigate compatible LWJGL versions and aligned native dependencies before changing them. Do not hide warnings as a substitute for compatibility validation.

## Conclusion
Baseline startup/build/exit verified; V01 not fully accepted due to resize rendering failure. Carry the defect into V02 and retest before closing V01.

## Closure update
V02.05 user-reported resize regression passed. V01 functional baseline accepted; native compatibility warnings remain open.
