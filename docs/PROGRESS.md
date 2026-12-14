# RPG Next Progress

Updated: 2026-12-14

V01 functional baseline accepted; resize defect closed by V02.05. [Report](experiments/V01-desktop-runtime.md).

V02 stage accepted: eight manual visual criteria passed, local build and normal exit successful at 7346a43c1f499d26c2740e6d4b82fcab321e8bea. V02.09 high DPI (125/150/200%) deferred until before a future restart; physical 4K unverified. [Report](experiments/V02-coordinates-and-viewport.md).

Java 25 / LWJGL native compatibility warnings remain open. Next: V03 map layers, occlusion, collision, grid movement and triggers. V03.01 map layers ACCEPTED: A01–A08 PASS; CI succeeded at bc2a78d; local uncached build/test and normal startup/exit verified at 131bcf30bfcdf570ac7fa9dded401478c5472695. V03.02 ground-anchor Y-sorting ACCEPTED: EXP-01–06 PASS, CI succeeded at d729850, local uncached build/test and successful desktop run/exit verified at acda2daf75aac6248c0efbac4bcbaeeeebc34ef6. V03.03 grid collision ACCEPTED: EXP-01–07 PASS, including fifteen regression checks; CI succeeded at 6d01cd5; local uncached build/test and successful desktop run/exit verified at e11fe3a34396976d3cd02d749b001c47a7e43e1a. Full repository Java coding-style lexical scan at 76265f6: 27 files, no single-line/unbraced if/else violations found. [V03 report](experiments/V03-map-layers-and-exploration.md). V03.04 smooth grid movement: D01–D18 confirmed; implementation and automated test sources added; CI run 49271531770 completed successfully; EXP-01–08 manual/final local acceptance pending. V03.05 not started. No production gameplay yet.

V02.09 reopened: user evidence 2880x1800 at Windows 200%, maximized window/backbuffer 2880x1659; HUD unreadably small. DPI-aware HUD correction implemented, CI and manual revalidation pending. V03.04 EXP-01 paused, no manual acceptance granted. Physical 4K and native warnings remain open.

V02.09 correction CI 49288902861 succeeded at 93b7113; user screenshot confirms automatic DPI 200%, maximized 2880x1659 window/backbuffer, dual-column enlarged HUD, FPS 60 and square tiles. Manual readability confirmation and remaining DPI regression checks pending; V03.04 EXP-01 still paused.
