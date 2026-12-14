# RPG Next Progress

Updated: 2026-12-14

## Current phase
V01 baseline verified on user Windows machine; resize rendering failed. V02 preparation.

## Completed
- Private repository, design and RES-01–14 research copied, AGENTS.md added.
- Gradle multi-module scaffold, Java 25, libGDX 1.14.2, Windows CI.
- JUnit Platform launcher fix verified by CI.
- Gradle Wrapper 9.9.4, Aliyun mirror and distribution checksum configured.
- User local clean/test/build and desktop startup/normal exit successful.

## V01
See [experiment report](experiments/V01-desktop-runtime.md).
Status: partially accepted; resize rendering failure remains open. Runtime warnings from LWJGL 3.3.3 on Java 25 require investigation.

## Next: V02
- Separate tile/world/screen coordinates and world/UI projections.
- Implement orthographic camera and viewport resize handling.
- Verify small/large maps, camera bounds, input mapping and resize/maximize; high DPI validation as available.
- Retest V01 resize acceptance.
- Investigate LWJGL compatibility separately; keep Java 25.
No gameplay implementation yet.
