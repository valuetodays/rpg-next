# V02 — Coordinates and viewport

Status: stage accepted; V02.09 200% manual regression PASS, 125%/150% manual coverage and physical 4K pending. Historical entries below preserve earlier observations.
Experimental parameters: tile 32, large map 80x60, small map 12x8, world ExtendViewport minimum 640x360, UI ScreenViewport. Bottom-left world origin. These are not final art specifications.

Controls: arrows move one tile per press; Tab switches map; C toggles follow; WASD moves free camera. Green rectangle is player; yellow tile is mouse target. HUD overlays top 130 screen units.

Acceptance:
1. Build and WorldGeometryTest pass.
2. Player tile (10,10) corresponds to world center (336,336).
3. Arrows change exactly one tile; resizing alone does not change player coordinates.
4. Camera follows and clamps at large map boundaries; small map is centered with empty margins.
5. C and WASD move camera independently of player.
6. Mouse tile highlight agrees with visible tile (outside HUD); negative/outside coordinates do not highlight.
7. Resize, maximize and restore: HUD remains at top left, tiles remain square, no stale projection.
8. Record window and backbuffer sizes at available DPI settings; do not claim 4K validation without evidence.
9. Close normally. Retest V01 resize defect.

No collision, real assets, smooth movement, or production UI. Native compatibility warnings remain separate. No runtime verification yet.

## HUD layout follow-up
User screenshot: 847x493, small map 12x8, camera (192,128), player (208,144), FPS 60. Camera center matches map center; opaque HUD obscures top of world. G toggles HUD; H toggles overlay (translucent, full window) and reserved (opaque, world viewport excludes top 130 units). Hiding HUD restores full world viewport. Mouse highlight suppressed over HUD. Verify both modes, resize and mouse mapping; implementation not yet runtime verified.

## Camera observability follow-up
User screenshots verify small map centering in hidden, overlay and reserved modes, with unchanged player and camera world coordinates in the two visible HUD modes. Add visible tile coordinate labels, five-tile grid lines, fixed orange/blue landmarks (no collision), viewport center crosshair, and player screen coordinates (top-left origin). HUD height now 152 units. On large map, compare arrow movement with follow enabled/disabled and WASD camera movement. Landmarks are diagnostic only. Build and visual acceptance pending.

## Manual acceptance update
User confirmed the three camera observability experiments (follow, non-follow, independent WASD movement) and the right map boundary experiment. These are user-reported manual passes; exact numeric observations and local HEAD were not supplied. Left, top and bottom boundaries, resize/mouse mapping and high DPI remain pending.

## V02.04 boundary acceptance
User confirmed the remaining left, upper and lower boundary experiments passed. Together with the previously accepted right boundary, V02.04 passes manual acceptance. Exact measured coordinates were not supplied; theoretical expected values are not recorded as measurements. Resize, mouse mapping and high DPI acceptance remain open.

## V02.05 viewport acceptance
User confirmed manual acceptance of horizontal and vertical resizing, shrinking, maximizing and restoring, with unchanged player tile/world coordinates, square tiles and HUD placement. V02.05 passes; the V01 stale projection resize defect is closed by manual regression acceptance. Exact window sizes and measurements were not supplied. Mouse mapping, high DPI and final build evidence remain pending.

## V02.07 screen-to-world acceptance
User confirmed manual acceptance after clarification of mouse mapping during camera follow and independent camera movement. Record V02.07 as user-reported pass, without fabricated numeric measurements. High DPI and final build/exit evidence remain pending.

## V02.09 deferred acceptance
Baseline reported: NVIDIA RTX 3070, 1920x1080, Windows display scaling 100%. User elects to defer 125%, 150%, 200% scaling tests until before a future computer restart to avoid disrupting work. Physical 4K remains unverified. Status DEFERRED, not PASS or FAIL; nonblocking for subsequent experiments. Final build and normal exit evidence remain required for V02 closure.

## Final acceptance — 2026-12-14
Local HEAD 7346a43c1f499d26c2740e6d4b82fcab321e8bea. `./gradlew clean test build`: BUILD SUCCESSFUL in 1s, 15 tasks (9 executed, 5 from cache, 1 up-to-date); not proof of uncached test execution. `./gradlew :launcher-desktop:run`: BUILD SUCCESSFUL in 7s, 6 tasks (1 executed, 5 up-to-date). All eight visual criteria V02.01–08 accepted by user; V02.09 deferred. Native access, Unsafe and unsupported JNI warnings persist, no crash observed. Stage accepted with explicit deferred coverage; V03 may proceed.


## V02.09 reopened — 2026-12-14

User reports Intel Iris Xe, active display 2880x1800, Windows scaling 200% (recommended), supported by display-settings screenshot and PowerShell output. V03.04 startup screenshot: window/backbuffer 1280x720, FPS 61. Maximized screenshot: window/backbuffer 2880x1659, FPS 61, square world tiles and centered player, but user reports HUD text too small to read comfortably. This is a confirmed HUD DPI defect, not a 4K test. Other DPI cases and mouse/resize regressions are not yet accepted in this environment.

### DPI-aware HUD correction (implementation pending visual verification)

Desktop explicitly uses HdpiMode.Pixels; the launcher supplies GLFW window content scale, not the framebuffer/window ratio (which is 1 on this Windows screenshot). HUD ScreenViewport uses inverse content scale; layout, line height, padding, overlay height, reserved world area, and raw mouse exclusion share HudLayout. The world ExtendViewport, collision, movement and camera logic are unchanged. Scale changes regenerate a 15-logical-pixel font using FreeType and locally installed Windows Segoe UI/Arial (not redistributed); default bitmap fallback is logged and not claimed sharp. Two columns at logical width >=1240; otherwise single column. HUD occupies at most 60% of window height, PgUp/PgDn pages the remaining rows; very narrow columns truncate long text with ellipsis. No F-key shortcuts. Current scale is visible in HUD. Source references: libGDX HdpiMode/ScreenViewport and GLFW window content scale documentation.

Automated layout tests cover 100/125/150/175/200%, same DPI at different resolutions, observed maximized size, windowed paging, reserved bounds and mouse exclusion. CI and actual 200% readability, overlay/reserved, mouse mapping, maximize/restore, small-map centering and normal exit pending. V03.04 EXP-01 manual acceptance paused; resume after this defect is corrected. Physical 4K remains unverified.

### V02.09 corrected maximized screenshot — 2026-12-14

CI run 49288902861 for correction commit 93b7113ef8c16d572fec0cd74e1d857b1aa84e68 completed successfully (https://github.com/valuetodays/rpg-next/actions/runs/49288902861). User supplied a corrected maximized screenshot at the previously documented 2880x1800 / Windows 200% environment: HUD reports DPI 200%, window/backbuffer 2880x1659, FPS 60, player tile (10,10), world and camera (336,336), player screen (1440,830). Two columns are visible, text is visibly enlarged and legible in the supplied screenshot without obvious overlap, and world tiles retain square geometry. This is screenshot evidence of the correction in maximized overlay mode, not explicit user confirmation of physical readability. Restore/windowed paging, reserved layout, mouse highlight/exclusion, small-map centering and normal exit remain pending. 125%/150% manual tests and physical 4K remain unverified. V03.04 EXP-01 remains paused.

### V02.09 200% DPI regression acceptance — 2026-12-14

User explicitly confirmed all seven manual regression checks passed on the Intel Iris Xe system at active display resolution 2880x1800 and Windows scaling 200%:

| ID | Manual check | Result |
|---|---|---|
| 01 | HUD text size and clarity on the physical display | PASS |
| 02 | Mouse cursor and highlighted tile alignment | PASS |
| 03 | H switches to reserved layout, HUD does not cover world, mouse mapping remains correct | PASS |
| 04 | Restore from maximized window: single-column HUD and PgUp/PgDn paging | PASS |
| 05 | Maximize again: two-column HUD and no stale projection | PASS |
| 06 | TAB switches to centered small map | PASS |
| 07 | 5 hides/restores HUD with correct map display | PASS |

These seven results are user-reported; no new screenshots, measurements, local HEAD or uncached build/normal exit logs accompanied this confirmation. The corrected maximized screenshot and CI run 49288902861 are the separately recorded supporting evidence. The HUD readability defect is closed for the observed 200% configuration. 100/125/150/175/200% layout calculations were covered by automated tests; the historical 100% manual baseline predates the correction. Manual 125% and 150% tests remain deferred, physical 4K remains unverified, and final local uncached build and normal exit on the corrected version remain pending. V02.09 is partially accepted, not fully closed across all DPI settings. Resume V03.04 EXP-01; no V03.04 movement acceptance inferred from DPI checks. No source-code change in this acceptance record.
