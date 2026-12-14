# V03 — Map layers and exploration

Status: V03.01 in verification; all manual functional criteria A01–A07 accepted by user; final local build/exit evidence (A08) pending.

## Scope

- V03.01 map layers
- V03.02 ground-anchor Y-sorting
- V03.03 grid collision
- V03.04 smooth grid movement
- V03.05 enter/interact/transfer triggers

Only V03.01 is implemented in this increment. Later experiments require separate discussion and acceptance. Java 25 compatibility and V02.09 DPI remain open.

## V03.01 — Map layers

Confirmed drawing order: ground, ground decoration, entities, foreground, independent UI. Normal trees are a single entity-layer object visually composed of trunk and canopy; special foreground elements may be separate. Collision and triggers will be independent logical data, not render passes; not implemented here.

The pure Java TileMap contains grid dimensions, tile size and bounds. ExperimentMap in engine-gdx contains immutable geometric presentation fixtures, separated from the renderer and the player's mutable position. Ground is a generated checker pattern based on grid dimensions. The existing 20x20 green player is preserved; it is drawn last in the entity layer, with no Y-sorting. Foreground uses a violet stripe overlapping the player's upper portion. Tan road, orange NPC, tree, building and V02 landmarks are diagnostic geometry, not production artwork. The purple stripe intentionally has no collision. Fixtures exist near initial spawn and map centers so both maps can be tested. No external asset, map loader, collision, interpolation or event framework.

Controls: arrows move one tile; TAB switches maps and centers player as before; C toggles camera follow; WASD moves free camera; G or 5 toggles UI; H toggles overlay/reserved layout; 1 ground, 2 decoration, 3 entities, 4 foreground; V toggles diagnostic grid, labels, mouse highlight and crosshair separately. The layer switches affect visibility only. G/5 also retains the existing viewport layout behavior.

### Acceptance checklist (partial evidence; see update below)

| ID | Criterion | Evidence |
|---|---|---|
| A01 | Ground below tan road; road below player/entities; purple foreground covers overlapping player; HUD above world | At initial spawn press 4 off/on, inspect green player. Move right once onto orange NPC: player covers overlapping NPC. |
| A02 | Each layer independently toggles | Press 1,2,3,4,5 one at a time off/on; V can hide diagnostic overlays for clarity. Restore all layers. |
| A03 | Layer toggles do not change player tile/world coordinates | Compare HUD before/after 1–4; hide/show HUD; move while entities hidden and restore. |
| A04 | Camera follow/free camera preserved | Move player; C then WASD; compare world coordinates, restore C. |
| A05 | Large/small map switch preserved | TAB both ways, confirm small map centered and overlap fixture visible near center. |
| A06 | Resize, maximize, mouse conversion preserved | Resize/restore, V on, hover tiles outside HUD; compare labels, HUD mouse tile. |
| A07 | Overlay/reserved/hidden HUD preserved | H and G/5; observe square tiles, layout, world coordinate stability. |
| A08 | Build, tests, normal exit | Record HEAD, run clean test build with --no-build-cache, launch and exit normally. |

Automated tests cover TileMap dimensions and half-open bounds, invalid grid sizes, immutable in-bounds presentation fixtures, and intended overlap geometry. They do not verify OpenGL drawing or user-visible occlusion; that requires manual acceptance. V02 WorldGeometryTest remains unchanged.

### EXP-01 manual acceptance update — 2026-12-14

User explicitly accepted all four initial observations: program starts normally; foreground partially covers player; hiding foreground reveals complete player; restoring foreground restores occlusion. A01 foreground subcriterion PASS (user-reported); other A01 layer relationships and A02–A07 remain pending. A08 startup portion PASS; local HEAD, build output and normal exit not yet supplied. No measured coordinates or screenshots were supplied with this acceptance.

GitHub Actions push run 49238208042 for commit bc2a78dc5e9e6a4d6ca4a45c1a121f29f57f55e9: completed, success (https://github.com/valuetodays/rpg-next/actions/runs/49238208042). CI build/test workflow succeeded; local uncached build and exit evidence still pending. V03.01 overall acceptance remains open.

### EXP-02 manual acceptance update — 2026-12-14

User confirmed all eight procedure steps passed: ground, decoration, entity and HUD layers independently hide and restore. Foreground hide/restore was already accepted in EXP-01. A02 PASS (user-reported). The eight steps do not independently establish the logical-coordinate comparison or movement while hidden, so A03 remains pending. No numerical coordinate readings, screenshots, or further build evidence were supplied. Next: verify unchanged logical coordinates when toggling visibility and movement while the entity layer is hidden; then verify remaining A01 ordering and V02 regressions.

### EXP-03 manual acceptance update — 2026-12-14

User confirmed all five procedure steps passed: observe initial player tile; hide entities with 3 without changing position; move right twice while hidden (tile X increases by two); restore entities and observe player at the new position; toggle ground, decoration and foreground without changing coordinates. A03 PASS (user-reported for the tested sequence); HUD hide/restore was accepted in EXP-02. No exact coordinate measurements were supplied. This validates visibility-independent movement in the experiment, not a general proof of complete domain/presentation decoupling. Next: remaining A01 drawing order, followed by V02 regression and final local build/exit evidence.

### EXP-04 manual acceptance update — 2026-12-14

User confirmed all five procedure steps passed: tan road covers ground; player covers road; with foreground hidden, green player covers overlapping orange NPC; restored foreground covers overlapping entities; overlay HUD appears above the world. Together with EXP-01, A01 PASS (user-reported). Entity overlap is intentional at this stage; collision and dynamic Y-sorting are not implemented. A01–A03 accepted; A04–A07 V02 regressions and A08 local build/test/exit evidence remain pending. No screenshots or numerical readings supplied for this update.

### EXP-05 manual regression acceptance — 2026-12-14

User confirmed all nine steps passed: camera follows player; free camera moves independently without changing player coordinates; follow mode restores; player and camera respect map boundaries; TAB switches between centered small map and normally displayed large map; resize/maximize/restore preserves square tiles and draw order; mouse tile highlight agrees with position; overlay/reserved HUD layouts work; hiding/restoring HUD preserves world display and coordinates. A04–A07 PASS (user-reported). The user noticed that returning to the large map after leaving its edge places the player near the center rather than restoring the previous edge position. This is intentional V02-compatible TAB behavior: each switch resets player tile to the target map's integer center and enables follow. No code change; actual destination spawn and map-transfer semantics belong to V03.05. No numerical measurements supplied. A01–A07 all accepted; A08 local HEAD, uncached build/test output and normal exit remain pending. V02.09 high DPI/physical 4K and Java 25 native warnings remain open separately.
