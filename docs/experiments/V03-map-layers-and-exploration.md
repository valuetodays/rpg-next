# V03 — Map layers and exploration

Status: V03.01 ACCEPTED (A01–A08 PASS); V03.02 ACCEPTED (EXP-01–06 and final build/run PASS); V03.03 ACCEPTED (EXP-01–07 and final build/run PASS); V03.04 ACCEPTED (EXP-01–08 and final build/run PASS); V03.05 ACCEPTANCE (D01–D16 and plan confirmed; I01–I04 and supplemental-test CI success; EXP-01 PASS; EXP-02–09 pending).

## Scope

- V03.01 map layers
- V03.02 ground-anchor Y-sorting
- V03.03 grid collision
- V03.04 smooth grid movement
- V03.05 enter/interact/transfer triggers

V03.01, V03.02 and V03.03 are implemented and accepted. Later experiments require separate discussion and acceptance. Java 25 compatibility and V02.09 DPI remain open.

## V03.01 — Map layers

Confirmed drawing order: ground, ground decoration, entities, foreground, independent UI. Normal trees are a single entity-layer object visually composed of trunk and canopy; special foreground elements may be separate. Collision and triggers will be independent logical data, not render passes; not implemented here.

The pure Java TileMap contains grid dimensions, tile size and bounds. ExperimentMap in engine-gdx contains immutable geometric presentation fixtures, separated from the renderer and the player's mutable position. Ground is a generated checker pattern based on grid dimensions. The existing 20x20 green player is preserved; it is drawn last in the entity layer, with no Y-sorting. Foreground uses a violet stripe overlapping the player's upper portion. Tan road, orange NPC, tree, building and V02 landmarks are diagnostic geometry, not production artwork. The purple stripe intentionally has no collision. Fixtures exist near initial spawn and map centers so both maps can be tested. No external asset, map loader, collision, interpolation or event framework.

Controls: arrows move one tile; TAB switches maps and centers player as before; C toggles camera follow; WASD moves free camera; G or 5 toggles UI; H toggles overlay/reserved layout; 1 ground, 2 decoration, 3 entities, 4 foreground; V toggles diagnostic grid, labels, mouse highlight and crosshair separately. The layer switches affect visibility only. G/5 also retains the existing viewport layout behavior.

### Acceptance checklist (A01–A08 PASS; evidence below)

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

### V03.01 final acceptance — 2026-12-14

User-supplied Windows UCRT64 terminal output:
- git pull: Already up to date.
- Local HEAD: 131bcf30bfcdf570ac7fa9dded401478c5472695 (matches remote main before documentation closure).
- ./gradlew clean test build --no-build-cache: BUILD SUCCESSFUL in 7s; 17 actionable tasks, 16 executed, 1 up-to-date. Build cache explicitly disabled; one task was up-to-date. Individual test counts were not supplied.
- ./gradlew :launcher-desktop:run: BUILD SUCCESSFUL in 5s; 6 actionable tasks, 1 executed, 5 up-to-date. User explicitly confirms normal startup and window close.
- Existing warnings remain: gdx-jnigen-loader 2.5.2 restricted System.load native access, LWJGL 3.3.3 terminally deprecated Unsafe.objectFieldOffset, and Unsupported JNI version from LWJGL ThreadLocalUtil. No crash reported; these warnings are not resolved or suppressed.

A08 PASS. All A01–A08 accepted using CI, local command output and user-reported manual observations. V03.01 formally closed. V02.09 high DPI and physical 4K remain deferred/unverified; Java 25 native compatibility remains open. TAB retains experimental center reset behavior; transfer semantics deferred to V03.05. No production gameplay, Y-sorting, collision, smooth movement or triggers implemented. Next: discuss V03.02 ground-anchor sorting design and acceptance before implementation.

## V03.02 — Ground anchor and dynamic entity occlusion

Status: ACCEPTED; EXP-01–06, CI and final local build/run PASS.

### Confirmed decisions (D01–D12)

- D01: Each entity has an independent ground anchor.
- D02: Stationary character anchor is the center of its logical tile.
- D03: Draw positions are calculated using anchor plus relative visual offsets.
- D04: Visual dimensions are independent of ground anchor.
- D05: Anchor is in world coordinates, independent of camera.
- D06: Ground location is a basis for later movement/collision/interaction; those rules remain independent.
- D07: Painter's algorithm within entity layer.
- D08: Descending ground Y (bottom-left world origin).
- D09: Ascending unique stable string ID for equal Y.
- D10: Sort every frame while entity layer is visible; fixed mode deliberately retains fixture order then player.
- D11: Sorting ignores image dimensions, camera and window size.
- D12: Other render layers are not Y-sorted.

### Implementation

GroundAnchor is pure Java; RenderEntity and its relative visual parts, union bounds and comparator are presentation code. A tree's trunk and canopy are drawn together as one entity. Player/NPC are 32x64; tree 96x128 or 96x96; house 128x96. All anchors are tile centers, including tree root and building ground reference. Entity IDs are unique per map including player; map variants preserve ID and anchor. No collision, smooth movement, pathfinding, scripting or asset loading. Dynamic player visuals may extend beyond map edge while the anchor is clamped, intentionally. Existing five passes and TAB reset behavior retained.

V toggles all diagnostics (grid, tile labels, mouse highlight, crosshair, entity bounds and anchor markers, HUD render order); Y switches dynamic sorting (default) and fixed ordering; B switches tree height 128/96. White thin rectangles mark visual bounds, yellow squares mark anchors. Debug markings draw after foreground; they are not part of the occlusion result. HUD retains existing controls and lists actual entity draw order, including offscreen objects (seven at most); HUD height increased from 152 to 208 to fit the extra lines. Press 4 to hide foreground when isolating entity occlusion. No F-key shortcuts.

Initial large map player (10,10) anchor (336,336), tree-0 (8,9) anchor (272,304), npc-0 (11,10) anchor (368,336), house-0 (13,9) anchor (432,304). TAB centers player and uses analogous fixture around that center. Tree front/back test: (8,8)/(8,10); NPC: (11,9)/(11,11); house: (13,8)/(13,10). Exact overlap is intentional until collision is implemented. Foreground stripe remains independently controlled and overlaps player at spawn.

### Acceptance

| ID | Criterion | Procedure / evidence |
|---|---|---|
| EXP-01 | Ground anchors | Initial feet at (336,336), tree root at (272,304); one tile moves anchor 32; free camera does not change world anchors. |
| EXP-02 | Tree occlusion | Hide foreground (4), compare player at (8,10) behind tree and (8,8) in front; HUD order flips; Y fixed mode always draws player after tree. V off for clean overlap. |
| EXP-03 | NPC occlusion | Compare (11,11) behind NPC and (11,9) in front; visible overlap and order flip. |
| EXP-04 | Visual size independence and building | Observe house in front/behind at (13,8)/(13,10); B changes tree height while anchor, ID and sort order stay fixed with stationary player. |
| EXP-05 | Stable equal Y | At (11,10), player and npc-0 both Y=336, npc-0 before player; repeat movement away/back, verify no flicker and same order. JUnit verifies mixed Y and reversed initial input. |
| EXP-06 | V02 and V03.01 regression | Verify follow/free camera, boundaries, TAB, resize/maximize, mouse mapping, five layers, hidden movement and HUD modes. |
| Final | Local build/test and normal exit | Record HEAD; clean test build --no-build-cache; launch and close normally. |

Unit tests cover tile center and finite anchors, descending Y/ascending ID, input-order invariance, movement across anchors, visual dimensions and variant identity, union bounds, immutable fixture data, unique IDs, in-bounds fixtures and actual reachable front/back overlap. They do not prove GPU output or visual acceptance.

### V03.02 EXP-01 acceptance — 2026-12-14

User screenshots show a player rectangle two tiles high and one tile wide, with its bottom-center ground anchor at the logical tile center. The tree root marker is at ground Y=304. The player visual rectangle spans portions of three tile rows because its lower edge is at the tile center; the user elected to retain this alignment for V03.02 and continue. Final asset offset/alignment is not frozen. No code change.

Measured HUD observations from consecutive screenshots:

| Observation | Player tile | Player world / anchor | Camera | Follow | Player screen (top-left) |
|---|---|---|---|---|---|
| Before horizontal movement | (10,1) | (336,48) | (336,180) | true | (640,624) |
| Right one tile | (11,1) | (368,48) | (368,180) | true | (640,624) |
| Down one tile | (11,0) | (368,16) | (368,180) | true | (640,688) |
| Independent camera movement | (11,0) | (368,16) | (320,180) | false | (736,688) |

World X increased by 32 on right movement, world Y decreased by 32 on down movement. During independent camera movement the player tile and anchor remained constant, screen X increased by 96, and the displayed draw order remained npc-1:976, house-1:944, tree-1:944, npc-0:336, house-0:304, tree-0:304, player:16. EXP-01 PASS for observed geometry, movement and camera independence. No initial-spawn screenshot at (10,10) was supplied; the equivalent anchor behavior was observed at the positions above.

GitHub Actions push run 49248721288 for commit d7298507c83988628a774d1d754392d4ea6b3e4e completed successfully (https://github.com/valuetodays/rpg-next/actions/runs/49248721288). Local final uncached build/test and normal exit evidence remain pending. Next: EXP-02 tree occlusion.

### V03.02 EXP-02 acceptance — 2026-12-14

Consecutive screenshots establish the relative order reversal for player and tree-0 (anchor at tile (8,9), Y=304), with Y DESC / ID ASC sorting active:

| Player tile | Player anchor | Player draw index | tree-0 draw index | Visible result |
|---|---|---|---|---|
| (8,10) | (272,336) | 5 | 7 | Tree trunk and canopy obscure overlapping player pixels |
| (8,8) | (272,272) | 7 | 6 | Player obscures overlapping lower trunk pixels |

Foreground remained ON in the screenshots but did not intersect the tested tree/player overlap. Debug outlines remained visible and do not participate in entity occlusion. User separately confirmed dynamic versus fixed sorting comparison passed (Y toggle off/on); no numeric readings or screenshots supplied for that comparison. EXP-02 PASS. No implementation change. Next: EXP-03 NPC occlusion; turn off foreground for isolation, verify player at (11,11) and (11,9) relative to npc-0 at (11,10), Y=336. The building overlaps the NPC's right edge, so inspect the unobstructed left portion or use the actual draw order.

### V03.02 EXP-03 acceptance — 2026-12-14

User screenshots establish relative order reversal for player and npc-0 (anchor at tile (11,10), world (368,336)), with Y DESC / ID ASC active:

| Player tile | Player anchor | Player draw index | npc-0 draw index | Visible result |
|---|---|---|---|---|
| (11,11) | (368,368) | 4 | 5 | NPC obscures overlapping player pixels on left; building and foreground also cover portions |
| (11,9) | (368,304) | 6 | 4 | Player obscures overlapping NPC pixels; foreground OFF |

EXP-03 PASS: the same anchor-based ordering works for NPCs and trees. No code change. Next: EXP-04, building front/back occlusion and visual-height independence, with foreground disabled. Final local build and exit remain pending.

### V03.02 EXP-04 acceptance — 2026-12-14

EXP-04.1: User screenshots establish front/back occlusion for house-0 at tile (13,9), ground anchor (432,304), with foreground OFF and dynamic sorting active:

| Player tile | Player anchor | Player draw index | house-0 draw index | Visible result |
|---|---|---|---|---|
| (13,10) | (432,336) | 5 | 6 | Building completely obscures green player rectangle; debug outline and anchor remain visible |
| (13,8) | (432,272) | 7 | 5 | Player covers overlapping building pixels |

EXP-04.2: Consecutive screenshots at player tile (13,8), anchor (432,272), camera (432,272), show B toggling tree height 128 to 96. Tree-0 visual top moves down by one tile (64 screen pixels at the observed 2x scale), while its bottom/root marker stays at the same screen position and world Y=304. Both screenshots show the identical complete draw order: npc-1:976, house-1:944, tree-1:944, npc-0:336, house-0:304, tree-0:304, player:272. Tree ID and ground anchor are unchanged. EXP-04 PASS for both building occlusion and independence of sorting from visual height. No code change. Next: EXP-05 equal-Y stable ordering at (11,10), then move away/back and observe unchanged tie order and no flicker.

### V03.02 EXP-05 acceptance — 2026-12-14

With dynamic sorting active and foreground OFF, user screenshots show the following sequence relative to npc-0 (anchor (368,336)):

| Observation | Player tile | Player anchor | Player draw index | npc-0 draw index |
|---|---|---|---|---|
| Initial equal Y | (11,10) | (368,336) | 5 | 4 |
| Move up | (11,11) | (368,368) | 4 | 5 |
| Return to equal Y | (11,10) | (368,336) | 5 | 4 |

The equal-Y order returns to npc-0 before player (ascending stable entity ID), consistent with the comparator and prior successful CI containing the reversed-input ordering test. At equal Y, the player covers the NPC; house-0 drawn later covers part of the player. User explicitly accepted stationary occlusion stability without flicker; this temporal observation is user-reported, not inferred from still screenshots. EXP-05 PASS. No code change. Next: EXP-06 regression of V02 and V03.01, followed by final local uncached build/test and normal exit. High DPI/physical 4K remain deferred and Java 25 native warnings remain open.

### V03.02 EXP-06 regression acceptance — 2026-12-14

User explicitly confirmed all eleven regression checks passed: (1) player movement with camera follow; (2) independent WASD camera motion without changing player coordinates or sorting; (3) restoring camera follow; (4) player anchor and camera boundary constraints; (5) TAB map switching with correct display and dynamic occlusion; (6) resize/maximize/restore with square tiles and unchanged occlusion; (7) mouse tile highlight alignment; (8) independent visibility of all five render layers; (9) movement while entity layer is hidden and correct position after restoring it; (10) overlay/reserved HUD modes; (11) toggling diagnostics without changing actual occlusion. These are user-reported manual results; no new screenshots or numerical readings were supplied for this group. EXP-06 PASS. TAB retains the previously accepted center reset behavior. All six manual experiment groups accepted; final local HEAD, uncached build/test output and normal startup/exit remain pending. V02.09 high DPI/physical 4K and Java 25 native compatibility remain separate open items. No code change.

### V03.02 final acceptance — 2026-12-14

User-supplied Windows UCRT64 terminal output:
- Local HEAD: acda2daf75aac6248c0efbac4bcbaeeeebc34ef6, matching remote main before documentation closure.
- ./gradlew clean test build --no-build-cache: BUILD SUCCESSFUL in 4s; 17 actionable tasks, 16 executed, 1 up-to-date. Build cache explicitly disabled; individual test counts not supplied.
- ./gradlew :launcher-desktop:run: BUILD SUCCESSFUL in 5s; 6 actionable tasks, 1 executed, 5 up-to-date; process returned to the shell successfully. Prior screenshots establish actual graphical execution; no crash reported.
- Existing warnings persist: restricted System.load native access in gdx-jnigen-loader 2.5.2, terminally deprecated Unsafe.objectFieldOffset in LWJGL 3.3.3, and LWJGL ThreadLocalUtil Unsupported JNI version. Warnings have not been resolved or suppressed.

All EXP-01–06 and final local build/run checks PASS. CI run 49248721288 for implementation commit d7298507c83988628a774d1d754392d4ea6b3e4e previously succeeded. V03.02 formally closed. Visual alignment of character rectangles remains intentionally offset from tile boundaries (ground anchor at tile center); final asset offsets are not frozen. V02.09 high DPI/physical 4K and Java 25 compatibility remain open. No collision detection, smooth movement, or triggers implemented. Next: discuss V03.03 independent grid collision data and acceptance criteria before implementation.

## V03.03 — Grid collision

Status: ACCEPTED; EXP-01–07, CI and final local build/run PASS.

### Confirmed decisions (D01–D10, 2026-12-14)

D01 tile-based collision; D02 visual and collision data independent; D03 immutable static collision and mutable dynamic occupancy managed separately; D04 single- and multi-tile static footprints (player/NPC occupy one tile each); D05 validate target before moving; D06 blocked movement preserves position; D07 rules in engine-core; D08 independent of camera, sprite size and layer visibility; D09 independent collision diagnostics; D10 four cardinal directions only, one tile per request.

### Implementation

TilePosition represents logical coordinates, CollisionMap holds an immutable set of blocked cells, EntityOccupancy maintains a bidirectional entity/cell index and GridMovement owns both. Attempt carries actor, direction, source, target, result and optional blocking entity ID. Validation priority is OUT_OF_BOUNDS, STATIC_BLOCKED, ENTITY_BLOCKED, SUCCESS. A successful move releases the source cell and occupies the destination. Initial occupants must be distinct, in bounds and on walkable cells. Player and NPC use identical rules. No libGDX dependency in core.

For each existing fixture centered on (x,y), tree at (x-2,y-1) blocks one cell; house blocks x+2..x+4 and y-1..y (six cells); three gray wall cells at x..x+2,y-3 are drawn as decoration, not Y-sorted entities. NPC starts at (x+1,y), and toggles to (x+1,y+1) on N if the move succeeds. Roads and foreground do not block. Each fixture has ten static cells. Both normal/short tree variants share the same collision map. Large map has two fixtures, small map one.

On initial large map: player (10,10), tree (8,9), NPC (11,10) or (11,11), house X=12..14 Y=9..10, wall X=10..12 Y=7. On small map the fixture center is (6,4); on large map after TAB it is (40,30). TAB resets all runtime positions, restores follow and selects the NPC next to that map's center (npc-1 on large, npc-0 on small); initial launch selects npc-0. This preserves earlier center-reset behavior, not persistent map state. If simultaneous arrow presses occur, priority is LEFT, RIGHT, UP, DOWN, and player movement is processed before N. These are experiment implementation choices.

Renderer derives moving NPC anchors and player position from GridMovement, with immutable presentation parts and stable entity IDs. Y sort and fixed ordering remain as before. X independently toggles collision outlines (red static, amber NPC, green player); default ON. V retains earlier diagnostics. HUD height 264 to show X/N controls, active NPC coordinates, and separate last player/NPC movement attempts. Hidden layer or diagnostic toggles do not affect rules. No interpolation, diagonal movement, NPC AI, pathfinding, physics, interactions or transfers.

Existing unbraced Java if statements in modified core and presentation code expanded to multiline blocks, per updated AGENTS.md. Existing V03.02 overlap test is geometric, not a claim that all overlapping tiles are walkable after collision is enabled.

### Acceptance procedure (pending)

| ID | Manual check |
|---|---|
| EXP-01 | On small map, reach each edge and attempt to move beyond it; OUT_OF_BOUNDS, unchanged tile and anchor. |
| EXP-02 | From (8,10) attempt DOWN into tree (8,9); from y=8 attempt DOWN into each wall cell at y=7; STATIC_BLOCKED. |
| EXP-03 | Approach each house cell from the free outside rows y=8 or y=11; verify all six target cells STATIC_BLOCKED. |
| EXP-04 | At (8,10) and (8,8), observe legal overlap with tree, and test tree root blocked before and after B; no change to static collision. |
| EXP-05 | Initially player (10,10), RIGHT blocked by npc-0. N moves NPC to (11,11); RIGHT succeeds into released (11,10); N blocked by player. UP blocked by NPC. Move LEFT and N returns NPC to (11,10). Verify rendered NPC anchor follows successful moves. |
| EXP-06 | Toggle 2, 3, 4, V, X independently; repeat blocked and successful moves; restore visuals and inspect unchanged rules. |
| EXP-07 | Regress camera follow/free and clamping, TAB center reset, window resize/restore, mouse mapping, HUD modes, layers and Y-sort at legal overlap positions. Old exact NPC/house overlap paths are no longer valid; test house front y=8 and legal rear/side approach y=11 or x=11/15, and equal-Y ordering at distinct tiles. |
| Final | Record HEAD, uncached clean test build, desktop startup/normal exit, existing native warnings separately. |

JUnit covers all boundaries, six static cells, both actors blocking each other, released and acquired occupancy, failed moves preserving state, invalid initial positions, immutable static data, all fixture coordinates, variant-independent logical state, NPC runtime anchor, and reset behavior. Actual graphics and interactions require manual observation. No acceptance result claimed yet.

### V03.03 EXP-01 acceptance — 2026-12-14

Initial large-map screenshot shows the expected ten local static cells (tree root, six house cells and three wall cells), player at (10,10), NPC at (11,10), and independent collision outlines and HUD. Four subsequent small-map screenshots verify boundary rejection:

| Direction | Player tile | Ground anchor | Attempted tile | Result |
|---|---|---|---|---|
| LEFT | (0,4) | (16,144) | (-1,4) | OUT_OF_BOUNDS |
| DOWN | (0,0) | (16,16) | (0,-1) | OUT_OF_BOUNDS |
| RIGHT | (11,0) | (368,16) | (12,0) | OUT_OF_BOUNDS |
| UP | (11,7) | (368,240) | (11,8) | OUT_OF_BOUNDS |

Player occupancy outline remains on the legal edge cell in each screenshot; camera remains at (192,128). At the top edge, the player visual rectangle extends outside the map while its anchor and occupied cell remain inside, consistent with V03.02 and the independent collision contract. EXP-01 PASS. GitHub Actions run 49262981685 for implementation commit 6d01cd58489f9257a53122400de9acd5d9dfc20a completed successfully (https://github.com/valuetodays/rpg-next/actions/runs/49262981685). Final local build/exit logs not yet supplied. Next: EXP-02 static tree and wall collision. On the current small map, use tree (4,3) approached from (4,4), and wall cells (6,1), (7,1), (8,1) approached from y=2; each downward attempt must return STATIC_BLOCKED without moving. No code change.

### V03.03 EXP-02 acceptance — 2026-12-14

Four user-supplied screenshots on the small map verify static collision with a tree root and all three independent wall cells. All attempted directions DOWN and results STATIC_BLOCKED:

| Object | Player tile | Ground anchor | Rejected target |
|---|---|---|---|
| Tree root | (4,4) | (144,144) | (4,3) |
| Wall | (6,2) | (208,80) | (6,1) |
| Wall | (7,2) | (240,80) | (7,1) |
| Wall | (8,2) | (272,80) | (8,1) |

Player occupancy remains on the source tile, and movement along the unblocked row y=2 succeeds. Tree visuals overlap player at (4,4) while the root rejects entry. Walls are ground decoration plus independent collision cells, not Y-sorted entities. EXP-02 PASS. No code change. Next: EXP-03 test all six house cells on the small map: x=8..10, y=3 from y=2 using UP; y=4 from y=5 using DOWN. Approach upper row via x=11 to avoid the house and NPC.

### V03.03 EXP-03 acceptance — 2026-12-14

User explicitly accepted all six building collision checks on the small map: targets (8,3), (9,3), (10,3) approached from y=2 using UP, and (10,4), (9,4), (8,4) approached from y=5 using DOWN. All six expected STATIC_BLOCKED results and unchanged source positions are accepted based on user-reported manual verification; no additional screenshots or numeric logs supplied. EXP-03 PASS. No code change. Next: EXP-04 verify legal visual overlap at (4,4) and (4,2), and unchanged tree-root collision at (4,3) before/after B changes tree visual height from 128 to 96.

### V03.03 EXP-04 acceptance — 2026-12-14

User explicitly accepted both visual/collision independence procedures on the small map: DOWN from (4,4) into tree root (4,3) returns STATIC_BLOCKED before and after B changes tree height from 128 to 96, with the same collision cell; the player can move through adjacent walkable cells and around the root via (5,4), (5,3), (5,2) to (4,2), where UP into (4,3) is also rejected. Visual overlap with the tree does not itself prevent movement. EXP-04 PASS, user-reported manual acceptance; no new screenshots or numeric logs supplied.

### V03.03 EXP-05 acceptance — 2026-12-14

User explicitly accepted the six-step dynamic occupancy procedure after TAB twice resets the small map to player (6,4), npc-0 (7,4):

| Step | Action | Accepted expected result |
|---|---|---|
| 1 | Player RIGHT | ENTITY_BLOCKED by npc-0 at (7,4) |
| 2 | N | NPC moves UP to (7,5), SUCCESS |
| 3 | Player RIGHT | Enters released (7,4), SUCCESS |
| 4 | N | NPC DOWN to (7,4) ENTITY_BLOCKED by player |
| 5 | Player UP | ENTITY_BLOCKED by npc-0 at (7,5) |
| 6 | Player LEFT, N | Player returns to (6,4), NPC returns to (7,4), SUCCESS |

NPC rendering, ground anchor and occupancy outline follow successful logical moves; both actors use identical blocking rules. EXP-05 PASS based on user-reported manual verification; no new screenshots or numeric logs supplied. No code change. Next: EXP-06 collision independent of layer visibility and diagnostic toggles, then EXP-07 regression and final local build/run.

### V03.03 EXP-06 acceptance — 2026-12-14

User explicitly accepted both rendering/collision independence procedures on the small map. With entity layer and collision outlines hidden (3, X), RIGHT from player (6,4) into npc-0 (7,4) is ENTITY_BLOCKED; N moves the NPC to (7,5), after which RIGHT succeeds into released (7,4). Restoring display shows the expected entity positions. For static collision, player moves to (4,4), hides decoration, entities, foreground, ordinary diagnostics and collision outlines (2, 3, 4, V, X); DOWN into tree root (4,3) remains STATIC_BLOCKED, RIGHT to (5,4) succeeds, and all displays are restored. EXP-06 PASS based on user-reported manual verification; no new screenshots or numeric logs supplied. No code change. Next: EXP-07 regression of camera, viewport, HUD, map switching, layers and Y-sorting using legal movement paths, followed by final local build/run.

### V03.03 EXP-07 regression acceptance — 2026-12-14

User explicitly confirmed all fifteen regression checks passed:

1. Normal movement on walkable tiles.
2. Rejected obstacle movement preserves player position.
3. Large-map camera follows player.
4. C and WASD enable independent camera movement without changing player position.
5. C restores camera follow.
6. TAB resets player to map center and initializes NPC and collision data correctly.
7. Window resize, maximize and restore preserve square tiles and aligned collision outlines.
8. Mouse highlight matches actual tile.
9. All five render layers toggle independently.
10. H toggles both HUD layouts correctly.
11. V and X independently control ordinary and collision diagnostics.
12. Y switches dynamic and fixed entity sorting.
13. B changes tree height without changing collision footprint.
14. Tree front/back occlusion remains correct on legal movement paths.
15. N synchronizes NPC ground anchor, occupied tile and draw order.

EXP-07 PASS based on user-reported manual verification; no new screenshots or numeric logs supplied. All seven manual experiment groups now accepted. CI run 49262981685 succeeded at implementation commit 6d01cd5. Final local HEAD, uncached clean test/build and desktop startup/normal exit logs remain pending. Full repository coding-style scan was previously incomplete due to tool-call limits and is not claimed as passed. V02.09 high DPI and physical 4K remain deferred; Java 25 native compatibility warnings remain open. No code change.

### V03.03 final acceptance — 2026-12-14

User-supplied Windows UCRT64 terminal output:
- Local HEAD from git head: e11fe3a34396976d3cd02d749b001c47a7e43e1a, matching remote main before documentation closure.
- ./gradlew clean test build --no-build-cache: BUILD SUCCESSFUL in 7s; 17 actionable tasks, 16 executed, 1 up-to-date. Build cache explicitly disabled; individual test counts not supplied.
- ./gradlew :launcher-desktop:run: BUILD SUCCESSFUL in 4s; 6 actionable tasks, 1 executed, 5 up-to-date; command returned successfully to the shell. Prior manual acceptance and screenshots establish graphical execution; no crash reported.
- Existing warnings persist: restricted System.load native access in gdx-jnigen-loader 2.5.2, terminally deprecated Unsafe.objectFieldOffset in LWJGL 3.3.3, and LWJGL ThreadLocalUtil Unsupported JNI version. They are neither resolved nor suppressed.

All seven manual experiment groups and final local build/run PASS. CI run 49262981685 at implementation commit 6d01cd58489f9257a53122400de9acd5d9dfc20a previously succeeded. V03.03 formally closed. V02.09 high DPI and physical 4K remain deferred; Java 25 native compatibility remains open. Full repository Java coding-style scan remains unverified because the earlier scan exceeded tool-call limits; the multiline braced if/else rule is in AGENTS.md. These are separate outstanding items, not claims of completed verification. No code change in closure. V03.04 smooth grid movement and V03.05 triggers are not implemented. Next: discuss logical occupancy, movement interpolation, input handling, camera follow and Y-sorting before implementing V03.04.


## V03.04 — Smooth grid movement

Status: ACCEPTED — implementation CI, EXP-01–08 and final local uncached build and desktop run/exit PASS. Baseline: a8fdaef9fedf1c856d321e680e405d5add45efb9.

### Confirmed decisions D01–D18 (2026-12-14)

- D01: retain source occupancy and reserve target throughout movement.
- D02: only IDLE and MOVING states.
- D03: logical tile changes only on arrival.
- D04: separate logical tile, target tile and realtime render anchor.
- D05: linear interpolation (LERP).
- D06: configurable duration; normal default 200ms per tile.
- D07: elapsed-time movement, independent of FPS.
- D08: non-interruptible step; at most one latest buffered direction.
- D09: hold arrows to move continuously one tile at a time.
- D10: revalidate collision for each step.
- D11: camera follows interpolated ground anchor, subject to existing clamp.
- D12: Y-sort on realtime ground Y, equal Y by ascending ID.
- D13: player and NPC share movement rules.
- D14: rules and occupancy in pure engine-core.
- D15: preserve SUCCESS meaning completed movement.
- D16: ACCEPTED means a request starts movement.
- D17: SUCCESS emitted once after arrival, occupancy conversion and logical coordinate update.
- D18: MovementResult and MovementState independent.

### Implementation contract

GridMovement owns EntityOccupancy, immutable step snapshots (MovementProcess), current MovementConfig and a stable ID-ordered process index. EntityOccupancy separately indexes official cells and target reservations. A request returns ALREADY_MOVING when applicable; otherwise checks boundary, static obstacle, official occupant, then reservation; the first accepted request wins. ACCEPTED reserves the target without moving logical position. At arrival the reservation becomes official occupancy, the source is released, process removed and exactly one SUCCESS returned. Both actor types use the same rules. No locks are needed in the single-thread game loop.

advanceToNextCompletion advances all active actors on a common timeline to the earliest arrival or end of supplied delta, commits all simultaneous arrivals in ID order, and returns unused time. MovementDriver consumes remaining frame time after processing completions and may start the next player step at the same boundary. Latest just-pressed direction replaces the buffer while moving; buffered direction wins over held direction at arrival. Simultaneous keys use LEFT, RIGHT, UP, DOWN priority; player request precedes N. Release stops after current step unless a discrete press is buffered. Blocked held requests may retry on a later frame. No movement events are dispatched in V03.04.

RpgNextGame and ExperimentMap consume the core render anchors. M switches NORMAL (200ms) and SLOW (2000ms); existing steps retain duration. X shows red static, green player, orange NPC and blue reservation outlines. HUD separates latest request from latest completion, actor state/logical/target/anchor, timing and buffer. TAB recreates map movement and input driver, preserves selected speed and existing center/follow reset, suppresses old held arrows until released. C, resize, layer visibility and sorting toggles do not alter movement. N while NPC moving returns ALREADY_MOVING. Existing fixture coordinates unchanged.

Not in scope: walk animations, running, A*, diagonal/free movement, physics, patrol AI, map events or transfers. V02.09 high DPI, physical 4K and Java 25 native warnings remain open.

### Acceptance plan (all pending)

| ID | Procedure / expected evidence |
|---|---|
| EXP-01 | Fresh large map player (10,10), anchor (336,336). Press M for SLOW, then tap LEFT once and release. Observe intermediate anchor X between 304 and 336, Y=336, smooth movement and exact arrival at (9,10), (304,336); repeat in NORMAL. Capture intermediate and final HUD or video. |
| EXP-02 | SLOW move from free cell; source remains green/orange, target blue, logical tile unchanged, request ACCEPTED; on arrival source free, target official, IDLE and single SUCCESS. |
| EXP-03 | Initial fixture: move player UP to (10,11); in SLOW press N (NPC targets (11,11)), then RIGHT before arrival; expect RESERVED_BLOCKED by npc-0. Reverse request order after reset to verify first reservation wins. |
| EXP-04 | Recheck map boundaries, tree, house, walls, official player/NPC occupancy; both successful and rejected moves in both modes. |
| EXP-05 | Tap once, hold then release, buffer two distinct directions, reverse during motion, test simultaneous priority and obstacle during held movement; no interruption or skipped tile. |
| EXP-06 | JUnit quantitative FPS/time-step test with 15/30/60/144/240 FPS and oversized delta; verify equivalent logical tile, elapsed fraction and anchor, no overshoot or dropped remainder; verify mode change mid-step. |
| EXP-07 | Large-map camera follows realtime anchor unless clamped; free camera remains independent; compare NPC/player realtime Y sort and equal-Y ID ordering, including fixed mode. |
| EXP-08 | TAB during movement resets old processes/reservations/buffer and centers new map; resize, C, hide/show entities during movement, repeated N, HUD layouts and V03.03 regressions. |
| Final | Record CI run and exact HEAD, Windows clean test build --no-build-cache and normal desktop startup/exit. Existing native warnings remain separately tracked. |

JUnit sources include interpolation and exact arrival, one-shot completion, occupancy/reservation conflicts, concurrent actor timing, config snapshots, invalid delta, held/buffered input, multiple frame rates, collision fixture regression, interpolated NPC ordering and new-map isolation. Tests are not considered passed until execution evidence is obtained. No manual acceptance claimed.

### V03.04 implementation verification — 2026-12-14

- Implementation commit: 76265f6c9204e9276bd4a86a46398ecfad682d45.
- CI run 49271531770 completed successfully (https://github.com/valuetodays/rpg-next/actions/runs/49271531770). The observed Build and test step runs gradlew.bat clean test build; individual JUnit counts not retrieved. Local agent environment only has JDK 21 and cannot clone GitHub directly; no independent local Java 25 run claimed.
- Full repository lexical coding-style scan: 27 Java files read in two batches, comments/string/character literals ignored, no unbraced or same-line-body if/else violations found. This is a source scan, not an AST-based lint tool.
- EXP-01–08 and final Windows uncached build/normal desktop exit remain pending; next is EXP-01 manual verification. V03.05 not started. Existing DPI/4K/native compatibility items remain open.

### V03.04 resumption after V02.09 HUD correction — 2026-12-14

V03.04 manual EXP-01 was paused for the high-DPI HUD readability defect. Correction commit 93b7113ef8c16d572fec0cd74e1d857b1aa84e68 passed CI 49288902861; user explicitly accepted seven 200% DPI regression checks. See [V02 report](V02-coordinates-and-viewport.md) for evidence and remaining coverage. Resume EXP-01 on corrected HUD; no movement experiment is marked PASS by the DPI acceptance. Local uncached build and normal exit evidence remain pending. No movement rule changes in this documentation update.

### V03.04 EXP-01 acceptance — 2026-12-14

User supplied an intermediate movement screenshot on the large map after the DPI correction. The source cell (35,30) has a green official occupancy outline, the adjacent target (34,30) has a blue reservation outline, and the rendered player ground marker lies between the source and target tile centers, with the visible label Y=976. This shows an intermediate rendered position distinct from the source center. HUD was hidden; exact elapsed time, duration, progress, render X, and completion result cannot be read from this screenshot. The user reported that movement was indeed smooth but slow in the observation mode; after being instructed to switch back to NORMAL and test movement, the user explicitly confirmed acceptance. No final screenshot or measured arrival duration was supplied. EXP-01 PASS based on intermediate visual evidence and user-reported acceptance, together with previously successful implementation and correction CI. The screenshot is not sufficient to independently close EXP-02 or measure FPS independence. No code change. Next: EXP-02, verify HUD-visible movement lifecycle, source/target occupancy conversion and separate ACCEPTED/SUCCESS results for player and NPC in SLOW mode. Final local uncached build/exit evidence remains pending.

### V03.04 EXP-02 acceptance — 2026-12-14

User explicitly confirmed all seven manual lifecycle checks passed: (1) source remains officially occupied during movement, (2) target displays blue reservation outline, (3) logical tile remains unchanged until arrival, (4) request ACCEPTED and state MOVING on start, (5) source released and target becomes official occupancy on completion, (6) logical tile updates, state becomes IDLE and Complete shows SUCCESS, (7) NPC follows the same rules. Earlier checklist screenshot showed the first six checks selected; after instructions for the small-map NPC test (N, npc-0 from (7,4) toward (7,5), SLOW mode), the user confirmed all seven. No additional in-game screenshots or numerical measurements supplied; results are user-reported, not independently measured. Exactly-once completion is covered by prior successful automated tests; a persistent last-completion HUD field alone does not prove event count. EXP-02 PASS. No code changes. Next EXP-03: verify first reservation wins in both request orders on the small map. Reset via TAB twice if currently on small map (or once from large), ensure player (6,4), npc-0 (7,4), SLOW mode, move player UP to (6,5) and wait for arrival. Common target (7,5). Case A: press N then tap RIGHT before NPC arrives; player request RESERVED_BLOCKED, blocker npc-0. Case B: reset and repeat positioning; tap RIGHT then press N before player arrives; NPC request RESERVED_BLOCKED, blocker player. Release direction keys immediately, do not hold to retry. Check final occupancy of winner and unchanged loser in each case. If attempted after arrival, ENTITY_BLOCKED is expected but does not count as reservation-conflict evidence. Final local uncached build and normal exit remain pending.

### V03.04 EXP-03 acceptance — 2026-12-14

User explicitly confirmed all seven manual checks passed on the small-map shared-target procedure. In case A (NPC first), the player request was RESERVED_BLOCKED with blocker npc-0; NPC reached (7,5) and player remained at (6,5). In case B (player first), NPC request was RESERVED_BLOCKED with blocker player; player reached (7,5) and NPC remained at (7,4). User also accepted the absence of duplicate occupancy or unintended co-location in both cases. These are user-reported outcomes for the specified procedure; no new in-game screenshots, measured timings or execution logs were supplied. Together with the earlier successful automated tests, EXP-03 PASS. No code changes.

Next EXP-04: static and dynamic collision regression on the small map, with HUD and X diagnostics enabled. Reset via TAB twice from small (once from large), with player (6,4) and npc-0 (7,4). In SLOW: RIGHT must return ENTITY_BLOCKED; press N and attempt RIGHT while NPC is moving, with source still occupied; wait until NPC reaches (7,5), then RIGHT must be accepted and complete at (7,4). N (NPC DOWN) and player UP must each return ENTITY_BLOCKED with the correct blocker. Reset, switch to NORMAL, and test tree from (4,4) DOWN into (4,3), boundary from (0,4) LEFT into (-1,4), wall from (6,2) DOWN into (6,1), house from (7,3) RIGHT into (8,3). Reach the wall from the reset spawn via two separate DOWN steps, then reach the house via RIGHT and UP. Static attempts must return STATIC_BLOCKED; boundary OUT_OF_BOUNDS. Every rejected attempt preserves logical tile and anchor, remains IDLE and creates no reservation; successful attempts still produce ACCEPTED followed by SUCCESS. For cross-mode regression, repeat the tree test in SLOW and the initial dynamic block/release sequence in NORMAL. HUD Complete retains the last completion and is not cleared by a rejected request. Final local uncached build and normal exit remain pending.


#### EXP-04 acceptance — 2026-12-14

Status: PASS (user manual acceptance, 11/11). The user explicitly confirmed all eleven checks in the experiment checklist: stationary NPC blocks Player; moving NPC retains source occupancy; released source becomes enterable; Player occupancy blocks NPC; NPC occupancy blocks Player; tree, wall, house, and map-boundary collision; rejected requests preserve position and create no reservation; NORMAL and SLOW use identical collision rules. No new screenshot, log, or measured timing was supplied. This is user-confirmed manual evidence, not a new CI execution. No implementation change was required. EXP-05 is next; final uncached local build and desktop startup/exit remain pending.

#### EXP-05 manual procedure — input buffering, continuous movement and turns

Use the small map, HUD and X collision diagnostics enabled. Reset to Player (6,4), NPC (7,4) via Tab twice from the small map (once from the large map). Use SLOW unless otherwise specified. Wait for IDLE before each new case.

- Single tap: tap LEFT and release, arrive at (5,4), remain IDLE without additional movement.
- Continuous movement and release: from (5,4), hold UP through (5,5) until the active target is (5,6), then release. Complete that step and stop at (5,6), with no further step or reservation.
- Latest-input buffer: reset; tap LEFT; while the first step is still MOVING, tap UP then DOWN separately, releasing each key. Observe Buffered change from UP to DOWN. Complete the first step at (5,4), then move DOWN to (5,3), with no UP step. Buffer clears when consumed.
- Reverse: reset; tap LEFT, then tap RIGHT during the active step. Finish LEFT at (5,4) before starting RIGHT back to (6,4). No mid-step interruption.
- Direction priority: reset; attempt simultaneous LEFT and RIGHT input, inspect first accepted target (5,4). If input reaches separate frames, repeat; manual keyboard timing alone cannot establish same-frame input with certainty. Confirm LEFT/RIGHT/UP/DOWN ordering against the implementation, not merely sequential key presses.
- Collision under held input: reset; NORMAL mode; hold DOWN until stopped at (6,2) by wall (6,1). Request STATIC_BLOCKED, no reservation into wall, no bypass. Release and confirm IDLE.

Acceptance remains pending until user reports the manual results.


### V03.04 EXP-05 acceptance — 2026-12-14

Status: PASS (user manual acceptance, 9/9). User explicitly confirmed single tap, held continuous movement, release completing the current step then stopping, buffering during movement, newest direction replacing earlier buffer, buffer clearing on consumption, reverse input not interrupting the active step, multi-direction priority, and held input respecting collision. No new screenshots, timings or logs accompanied the confirmation. The priority check is user-reported and consistent with the implementation's LEFT > RIGHT > UP > DOWN selection; manual key timing does not independently establish that all keys arrived in the same frame. No production code changes required.

### V03.04 EXP-06 — quantitative frame-time independence

Existing SmoothMovementTest and MovementDriverTest cover exact arrival, one-shot completion, leftover time, mode changes applying only to new steps, concurrent actor timeline, 15/30/60/144/240 FPS, and collision under an oversized delta. Add MovementTimingTest to quantify both NORMAL (0.2s/tile) and SLOW (2s/tile) for five fixed frame rates, a repeating irregular delta sequence, and a single oversized delta: 14 cases. All use the actual MovementDriver and GridMovement, not a separate simulation of the movement formula. From (1,1), hold RIGHT for 5.5 tile durations (1.1s or 11s). Assert logical tile (6,1), target (7,1), progress 0.5, render anchor (224,48), official source occupancy and target reservation. Release input and advance half a duration plus 0.01s: assert (7,1), anchor (240,48), IDLE, no process/reservation, SUCCESS, correct source release and target occupancy. Advance additional time without input and assert no extra completion. Each successful case prints a TIMING line with measured model state. Simulated delta time tests do not establish hardware FPS, wall-clock latency or actual rendering performance. Run locally using ./gradlew :engine-core:test :engine-gdx:test --rerun-tasks --no-build-cache --info; inspect TIMING lines and BUILD SUCCESSFUL. CI and local evidence pending; EXP-06 not yet accepted.


### V03.04 EXP-06 acceptance — 2026-12-14

Status: PASS, 14/14 timing scenarios. User supplied Windows Git Bash execution log (local HEAD 4b4fa00fce0672d91219548bc41b07effcb7554d, JDK 25.0.2 toolchain, Gradle 9.9.4). Command: `./gradlew :engine-core:test :engine-gdx:test --rerun-tasks --no-build-cache --info`. Both test executors ran and generated HTML/XML reports; BUILD SUCCESSFUL in 2s, 7 actionable tasks: 7 executed. CI run 49302188378 for the same commit independently confirmed completed/success.

| Simulated schedule | NORMAL frames | SLOW frames | Result |
|---|---:|---:|---|
| 15 FPS | 17 | 165 | PASS |
| 30 FPS | 33 | 330 | PASS |
| 60 FPS | 66 | 660 | PASS |
| 144 FPS | 159 | 1584 | PASS |
| 240 FPS | 264 | 2640 | PASS |
| IRREGULAR | 12 | 109 | PASS |
| SINGLE_DELTA | 1 | 1 | PASS |

All NORMAL rows printed elapsed=1.100000000 and all SLOW rows elapsed=11.000000000; every row printed logical=(6,1), target=(7,1), progress=0.500000000, anchor=(224.0000,48.0000), released=(7,1), IDLE PASS. The test assertions additionally cover source occupancy, target reservation, exact final anchor (240,48), successful arrival, cleared process/reservation and unchanged completion record during additional idle time. Existing core and driver tests also ran successfully in the same Gradle invocation. Frame counts include a shortened final step where necessary. These are deterministic model/driver results, not a hardware FPS benchmark or measurement of wall-clock input latency. No production code change. The full clean build of all modules and normal desktop exit remain pending for final acceptance.

### V03.04 EXP-07 — interpolated Camera and Y-Sorting

Manual procedure (pending). Maximize desktop window; enable HUD, V diagnostics, entities layer and dynamic Y DESC / ID ASC sorting. Turn off foreground layer if it obscures the view. Use SLOW (M). Camera: switch to large map via TAB (reset to center (40,30), follow=true); tap LEFT on the free adjacent tile. Compare realtime Player Render anchor and Camera coordinates during movement (away from clamp limits), while logical tile stays at source; verify final anchor/camera (1264,976) at (39,30). Toggle C off; move LEFT again and confirm camera remains stationary while the player moves. Use WASD to independently move camera, verify unchanged player logical/render anchor after stopping; toggle C on and confirm follow resumes.

Sorting: switch to small map (spawn Player (6,4), npc-0 (7,4)). With dynamic sorting and equal stationary ground Y=144, npc-0 precedes player (ID ASC). Tap UP and wait for Player (6,5), Y=176, then Player precedes npc-0. Tap DOWN and immediately press N (release direction key); Player moves to (6,4), npc-0 moves to (7,5), both on distinct columns. Watch realtime anchor Y and Draw order change relative ordering while one or both actors are in motion: higher Y rendered first. After arrivals, npc-0 precedes player. Exact equality at an intermediate frame need not occur; stationary equal-Y case covers tie-breaking. HUD Draw order displays integer-truncated Y, while comparator uses actual float anchor Y, so use actor Render anchor and relative order rather than requiring integer display ties to imply equality. Existing MovementDriverTest.npcAnchorChangesBeforeLogicalTileAndSortUsesIt covers interpolated NPC anchor, comparator reversal before logical arrival and exact-Y ID tie. Press Y to FIXED, confirm fixture order remains unchanged across a further legal move; press Y again to restore dynamic sorting. No modification to movement rules or new production features. Manual acceptance pending.


### V03.04 EXP-07 acceptance — 2026-12-14

Status: PASS (user manual acceptance, 9/9). User explicitly confirmed all nine checks: Camera follows realtime render anchor during movement; Camera does not wait for logical coordinate updates; disabling follow isolates camera from player motion; WASD independently moves camera; re-enabling follow restores tracking; Player/NPC sorting uses realtime ground Y; order changes during motion; exact equal Y uses ascending ID; FIXED/dynamic switching is correct. These are user-reported manual results, not new screenshots or quantitative measurements. Prior successful MovementDriverTest supports interpolated NPC ordering and exact tie behavior. No production changes.

### V03.04 EXP-08 — state cleanup and regression

Manual procedure (pending). Keep HUD, V diagnostics and X collision visible; use SLOW mode except as noted. Reset small map via TAB twice if currently small, once if large. Player starts (6,4), npc-0 (7,4).

A. Map switch while moving: tap LEFT, tap UP while MOVING (buffer UP), press N to start NPC, then TAB before the player arrives. On large map verify Player (40,30), Follow=true, both actors IDLE, targets absent, Buffered null, no blue reservations and request/completion cleared. Wait >2s without input; no old step resumes. Switch back to small and verify original spawns; press LEFT and verify new movement. Repeat map switch with an arrow held through TAB; verify new map remains stationary until all arrows released, then a fresh press works. Verify SLOW mode retained.

B. Presentation changes during movement: use large map center and SLOW. Tap LEFT, toggle C while moving and confirm step completes at (39,30) even with follow disabled. Reset via TAB twice; repeat LEFT while restoring/maximizing window, verify correct completion and square tiles. Reset again; tap LEFT and press 3 to hide entities during movement; after arrival re-enable and verify correct final render position. Repeat LEFT from a free tile while toggling H between overlay and reserved HUD; confirm movement completes and mouse mapping remains correct afterward. G/5 hide/show and V/Y/X diagnostics must not alter movement state; verify on legal steps as desired. Use separate steps when necessary, rather than trying all toggles in one two-second window.

C. Repeated NPC request: reset small map, press N twice in quick succession while MOVING. Second request ALREADY_MOVING, original target (7,5) unchanged, final SUCCESS and IDLE, no duplicate occupancy/reservations. N again after completion returns NPC to (7,4).

D. Regression: NORMAL mode, reset small. RIGHT into stationary NPC ENTITY_BLOCKED. Move LEFT twice to (4,4), then DOWN into tree STATIC_BLOCKED. Confirm rejected steps leave state IDLE, anchor unchanged, no blue reservation. Tap UP into a free tile and confirm SUCCESS. Check V03.03 layer toggles and collision markers remain functional, small map centered, mouse highlight aligned after resize and HUD layout changes. Prior EXP-04 covers broader static/dynamic collision matrix; EXP-08 is a targeted regression, not a new exhaustive collision campaign.

After manual EXP-08 acceptance, pull main and run full local `./gradlew clean test build --no-build-cache` and `./gradlew :launcher-desktop:run`, close normally, provide exact HEAD and terminal logs for final stage acceptance. Existing native warnings and deferred DPI coverage remain separate. EXP-08 and stage closure pending.


### V03.04 EXP-08 acceptance — 2026-12-14

Status: PASS (user manual acceptance, 14/14). User explicitly confirmed every checklist item: map switching clears Player/NPC movement, target reservations, input buffer and old request/completion records; new map restores initial coordinates and Camera follow; held direction from old map is suppressed until release; toggling Camera follow, resizing, hiding/showing entities, changing HUD layout/visibility, and V/Y/X diagnostics do not affect movement; repeated NPC request returns ALREADY_MOVING and NPC accepts a new request after arrival; static/dynamic collision regression passes; map layers, mouse mapping and small-map centering remain correct. These results are user-reported manual evidence; no additional screenshots or logs were supplied. No production code changes.

### V03.04 final stage verification — pending

All eight experiment groups have passed; this is not yet final stage acceptance. EXP-06 quantitative matrix 14/14 and both core/gdx test tasks already passed locally without cache at 4b4fa00, with CI 49302188378 successful. For final verification, close the existing desktop instance, fast-forward main, record exact HEAD and working-tree status, then execute `./gradlew clean test build --no-build-cache` from the repository root. Confirm BUILD SUCCESSFUL and executed test tasks. Execute `./gradlew :launcher-desktop:run`, confirm desktop window opens, verify one legal player move in NORMAL mode and one map switch, close via the normal window close control, and confirm BUILD SUCCESSFUL. Record any native warnings verbatim and note whether startup/exit succeeds. User should supply terminal output including HEAD, working-tree status, full build result and run/exit result. Final ACCEPTED status requires these results; V03.05 remains not started. Deferred 125%/150% DPI manual tests, physical 4K coverage and Java 25/LWJGL native warnings remain separately tracked and are not implicitly resolved by successful stage verification.


### V03.04 final acceptance — 2026-12-14

Status: ACCEPTED. User-provided Windows Git Bash log at HEAD `7c09ee199681077fcae425a08e2cda3aed213acf`; `git status --short` returned no output (clean at check time).

- `./gradlew clean test build --no-build-cache`: BUILD SUCCESSFUL in 3s; 17 actionable tasks: 16 executed, 1 up-to-date.
- `./gradlew :launcher-desktop:run`: BUILD SUCCESSFUL in 16s; 6 actionable tasks: 1 executed, 5 up-to-date.
- EXP-01–08: 8/8 PASS. EXP-06: 14/14 quantitative scenarios; CI 49302188378 successful.

The run task completed successfully without a crash reported in the submitted log. Final smoke-test movement and map switching are not separately evidenced by the terminal output; those functional behaviors were already manually accepted in EXP-01–08. No additional test counts inferred.

Observed warnings remain open: restricted java.lang.System::load via SharedLibraryLoader (gdx-jnigen-loader 2.5.2); recommendation --enable-native-access=ALL-UNNAMED; terminally deprecated sun.misc.Unsafe::objectFieldOffset via org.lwjgl.system.MemoryUtil (LWJGL 3.3.3); [LWJGL] [ThreadLocalUtil] Unsupported JNI version detected, this may result in a crash. Please inform LWJGL developers. Successful execution does not establish future-JDK compatibility. Deferred DPI coverage and physical 4K remain separate. No production code change. Verified baseline is the user's HEAD, not the closure documentation commit. V03.05 map events/triggers pending design.


## V03.05 — Map events and triggers

Status: ACCEPTANCE — I01–I04 and supplemental-test CI success; EXP-01 PASS; EXP-02–09 pending.

Baseline: `3367de95a4574d7e80a4bd25101ad3bb7921b536` (documentation closure of V03.04; accepted code at `7c09ee199681077fcae425a08e2cda3aed213acf`).

### Confirmed decisions

- **D01 — Logical arrival is the basis of movement-driven position triggers (confirmed by user, 2026-12-14).** Evaluate tile/region enter and leave triggers only after a successful step has committed official occupancy and logical position and produced SUCCESS. ACCEPTED, intermediate MOVING/render-anchor positions and rejected requests do not generate these position-change notifications. Consume each successful step's completion once; do not poll a stationary tile per render frame as a new arrival. Trigger semantics are independent of rendering FPS, Camera and HUD. This is a trigger-evaluation boundary, not a guarantee that any specific event executes: matching and conditions still apply. Active interaction, map loading/transfers and script-driven changes are separate topics; their rules, event delivery interface, ordering, repeat policy and movement control remain open.

- **D02 — Explicit runtime coordination (decision delegated to AI by user, 2026-12-14; option C selected).** GridMovement owns movement rules and completion results, not map event definitions or execution. The map event system owns trigger matching, conditions and action handling. Neither subsystem directly depends on the other subsystem. An upper-level runtime coordinator consumes each SUCCESS completion once and supplies the relevant position-change facts to the map event system at each movement-completion boundary, before deciding on subsequent movement or consuming the next time slice. Simultaneous completions are already committed by GridMovement before notification; ordering and event execution/locking/time-consumption policies are separate decisions. Use explicit synchronous coordination in the game update flow, not a global event bus or asynchronous message queue. Keep core event rules in pure Java engine-core. Concrete coordination class placement and notification data types remain open.

- **D03 — Unified grid-region model (decision delegated to AI by user, 2026-12-14; option B selected).** Treat a single tile as a one-tile region. Regions are defined by logical tile membership, independent of render pixels, layers and collision. For each successful step, compare source and destination membership in each relevant region: outside→inside is ENTER, inside→outside is LEAVE, outside→outside and inside→inside produce neither for that region. Regions may overlap and a tile may belong to multiple regions; region membership is not exclusive occupancy. Re-entering yields a new ENTER candidate, not necessarily a new event execution; repeat policy, conditions, ordering and map lifecycle remain separate decisions. Concrete representation, serialization and first-version support for irregular region configuration remain open.

- **D04 — Event-to-trigger relationship (decision delegated to AI by user, 2026-12-14; option B selected).** Each map event definition owns one or more triggers, with OR semantics: any matching trigger makes that event a candidate for condition evaluation. Conditions and actions belong to the event, rather than being duplicated per trigger. Deduplicate by event ID within the same trigger fact in the active map's event scope, so multiple matching triggers do not produce multiple candidates for that event. Distinct facts remain distinct; the policy governing execution across facts, execution in progress, condition changes and repeated execution is deferred. Do not introduce compound AND trigger expressions; requirements on current game state belong to conditions. Concrete data types and serialization remain open.

- **D05 — Active interaction targets the adjacent facing tile (AI-selected under user-delegated technical design, 2026-12-14).** Distinguish passive position-change triggers (ENTER/LEAVE under D01–D03) from an explicit INTERACT request. For the initial grid-based interaction model, an idle actor's committed logical tile plus its cardinal facing direction determines exactly one adjacent target tile; do not use render-anchor distance, diagonal search, or automatic interaction with objects behind the actor. An in-bounds target may be non-walkable or occupied: interaction is not a movement request and does not require entering that tile. Out-of-bounds targets match nothing. Accept discrete interaction presses, not per-frame repetition while held; ignore interaction requests during that actor's MOVING state in this initial model, without queuing them. Facing state must exist independently of movement state, with initial facing and update rules to be specified during implementation design; no production code is changed here. Actor permissions, candidate ordering, event execution/locking and repeat policies are separate decisions.

- **D06 — Actor eligibility and map transfer restriction (2026-12-14).** User explicitly specified that NPCs do not enter new maps. For V03.05, NPC movement cannot trigger a map transfer, either for the NPC or indirectly for the player; map transfer is a player-only capability, and the transfer action must enforce this restriction independently of trigger matching. Technical policy selected by AI under delegated design: movement completion facts continue to be produced identically for Player and NPC; event definitions default to Player eligibility, and may explicitly opt in NPCs for non-transfer events. Actor eligibility is checked before event execution; it must not affect collision, occupancy or movement SUCCESS. An NPC may enter a walkable transfer tile without transferring maps; all existing collision and reservation rules still apply. NPC-triggered events that contain map-transfer actions are ineligible. No autonomous inter-map NPC movement, cross-map NPC persistence, or scripted NPC relocation is introduced in this stage. Exact representation and event ordering remain open.

- **D07 — Event repeat policies (confirmed by user, 2026-12-14).** Support REPEATABLE (each eligible trigger fact may execute), ONCE_PER_MAP_LOAD (one successful execution per active map load; a new load resets eligibility), and ONCE (one successful execution per game progression, retained across map changes). Mark an event completed only after successful execution; unmatched conditions and failed execution do not consume its opportunity. This is separate from D04 per-fact deduplication. For V03.05 retain runtime state only; future save/load integration for ONCE is intended but not implemented here. Execution-in-progress protection, failure side effects, event state key representation, ordering and map lifecycle details remain to be designed.

- **D08 — Deterministic event ordering (AI-selected under prior user-delegated technical design, 2026-12-14).** Each event definition has an integer priority defaulting to zero. Within one trigger fact, deduplicate matching event candidates under D04 and sort by descending priority, then ascending stable event ID. Execute serially; re-evaluate eligibility, repeat state and conditions immediately before each event begins, so earlier actions can change later eligibility. Serial execution does not block the render thread. Cross-fact ordering, simultaneous actor completions, map-transfer invalidation and movement control remain separate decisions.

- **D09 — Scoped movement control (confirmed by user, 2026-12-14).** Support NONE (no free-movement restriction), PARTICIPANTS (restrict free movement of event participants), and ALL (restrict free movement of all actors on the current map). Ordinary dialogue defaults to PARTICIPANTS; unrelated NPCs may continue normal activity. Movement locks are independent of IDLE/MOVING and prevent new free-movement requests, not completion of an accepted step. Acquire the relevant restriction before allowing further free-movement requests; let already accepted steps complete normally. If an action requires stationary participants, wait for the required actors to reach IDLE before starting that action; no render-thread blocking. Release the corresponding lock when the event ends. Unrelated actors' completion facts still reach the coordinator; they must not interrupt the active event. Queueing, revalidation of interaction targets after movement, buffer/held input and failure/transfer cleanup details are deferred. Future script-controlled movement is conceptually separate from free movement and is not implemented in this stage; no full patrol AI, dialogue or script engine is in scope.

- **D10 — Serial event queue and execution lifecycle (AI-selected under the user's prior delegation of technical decisions, 2026-12-14).** At most one map event execution is RUNNING at a time in the initial runtime. Queue eligible candidates in trigger-fact arrival order (FIFO); within each fact apply D08 priority descending and stable event ID ascending. No preemption or parallel execution. An execution instance has PENDING, RUNNING, COMPLETED, FAILED or CANCELLED state, independent of its event definition and repeat policy. Coalesce further matches of the same event ID within the current map runtime while that event is PENDING or RUNNING, regardless of triggering actor; this deliberately suppresses additional occurrences rather than replaying them after completion, a first-version scope limitation. Other eligible events may queue. Immediately before starting, recheck map/runtime validity, actor existence/eligibility, repeat policy and conditions. For INTERACT also revalidate original target identity (when applicable), adjacency/facing and interaction eligibility; a stale request must not retarget automatically. ENTER/LEAVE facts describe committed historical transitions; do not require current membership to still match the transition, unless an explicit condition requires it. Only COMPLETED consumes a one-shot opportunity under D07; terminal paths release execution ownership and relevant movement locks. Do not block rendering while waiting or running. Ordering of simultaneous actor facts, map transfer invalidation and detailed input/timing cleanup remain open.

- **D11 — Map-transfer lifecycle (confirmed by user, 2026-12-14).** Separate static map/event definitions, per-map-load runtime state, and game-wide progression. Validate destination map and legal spawn, including occupancy against destination initial actors, before committing the transfer; a validation failure leaves the original map intact. On a successful transfer, complete the initiating transfer execution rather than cancelling it, record its successful repeat-policy outcome, discard the old map runtime (movement processes, occupancy/reservations, input buffer, movement locks and ONCE_PER_MAP_LOAD records), and cancel remaining old-map queued executions. Preserve game-wide ONCE records and player/global progression; do not implement disk persistence in this stage. Recreate destination NPCs from initial definitions; NPCs do not travel across maps. Initialization of destination positions is not a successful grid step and produces no synthetic ENTER/LEAVE or SUCCESS; do not introduce MAP_ENTER in this stage. This prevents immediate automatic return transfers at a spawn tile. Map teardown is distinct from interrupting an accepted step within a still-active map. Exact same-boundary scheduling and input/elapsed-time cleanup remain open.

- **D12 — Continuous-movement input and elapsed-time integration (confirmed by user, 2026-12-14).** At each successful movement completion, perform event matching and scheduling before authorizing the next free-movement request; any applicable event lock must take effect before that request. Do not interrupt an already accepted grid step on an active map. When Player becomes movement-locked, clear the buffered direction, ignore new free-movement inputs without buffering, and suppress held directional input after unlocking until all direction keys have been released; only fresh input may initiate another step. NONE events do not themselves clear input or restrict continuous movement. Continue consuming elapsed-time slices for existing accepted movements, unrelated unlocked NPC movement and event processing as applicable; locking Player must not freeze unrelated NPCs or discard their elapsed time. Do not spend remaining time on new free movement by a locked actor. On successful map replacement discard the remainder belonging to the old map update, clear old input and require fresh directional input in the new map. Exact arbitration of simultaneous completions and action timing remain separate decisions. No code or new test execution in this update.

- **D13 — Deterministic simultaneous-completion scheduling (confirmed by user, 2026-12-14).** Preserve V03.04's completion boundaries: earlier logical completion times precede later ones; within one boundary all simultaneously completed grid steps commit their logical positions and occupancy before any event notification. Consume the resulting completion facts in ascending stable Entity ID order, using GridMovement's existing ordering rather than a new player-first or NPC-first policy. Each fact's candidates follow D08 priority descending and Event ID ascending; across facts preserve D10 FIFO without global priority reordering. If map replacement succeeds, cancel remaining old-map candidates/facts rather than process them in the destination runtime. Render FPS is not an ordering key. The existing movement rules and completion ordering are unchanged by this decision; event scheduling still requires implementation and verification.

- **D14 — Minimal condition capability (confirmed by user, 2026-12-14).** Conditions are read-only boolean predicates evaluated immediately before an event begins, not actions that mutate state. The initial implementation supports Game Flag (compare a named game-wide boolean flag with the expected value; unset flags default to false) and Actor In Region (check the relevant actor's current committed logical tile against a specified region). All configured conditions must hold (AND); an empty condition collection evaluates true. A false condition skips the execution without consuming the one-shot opportunity. Global flags survive map changes in the current game session. No nested AND/OR/NOT expression language, numeric or string variables, inventory, quest, combat, time, random, or general scripting conditions in this stage. Actor eligibility, repeat policy and interaction validity remain separate checks under D06/D07/D10. Concrete Java representation is left to implementation design.

- **D15 — Minimal action capability (AI-selected under prior user-delegated technical design, 2026-12-14).** Each event defines one or more actions, executed serially in definition order. Initial action types: SHOW_MESSAGE (diagnostic message, immediate), SET_FLAG (set game-wide boolean flag, immediate), WAIT (nonblocking logical elapsed-time wait), WAIT_FOR_CONFIRM (nonblocking wait for a discrete player confirmation), and TRANSFER_MAP (validated map replacement with specified spawn, subject to D06/D11). Action execution outcomes are RUNNING, SUCCESS and FAILED, distinct from event execution lifecycle. SUCCESS advances to the next action, RUNNING retains the current action without blocking the render loop, FAILED stops the sequence. Only success of all actions completes the event. TRANSFER_MAP, if present, must occur once and be the final action; reject invalid definitions rather than carry an old-map execution into a new map. Time integration, confirmation input arbitration, concrete action types and validation are to be specified in the implementation plan. No full dialogue, scripting, inventory or combat system in this stage. D16 determines partial-failure effects and cleanup.

- **D16 — Failure and terminal cleanup (confirmed by user, 2026-12-14).** Events are sequential workflows, not transactions. On any failed action stop the event immediately, mark FAILED, preserve effects of already successful actions, and do not run subsequent actions. Do not provide event-wide rollback or compensation infrastructure. State-mutating actions must preserve their own core invariants; in particular prepare and validate destination runtime before committing TRANSFER_MAP, leaving the current map intact on preparation failure. Only COMPLETED consumes a one-shot opportunity under D07. Do not automatically retry or resume from the failed action; a later eligible trigger may start again from the first action, subject to ordinary checks. Partial effects may influence later conditions or retries; future non-idempotent reward actions require dedicated safeguards and are out of scope. Every terminal path (COMPLETED, FAILED, CANCELLED) releases execution ownership, event-owned movement locks and pending wait/confirmation state, respecting D11/D12 map and input cleanup. Record event ID, execution context, failing action index/type and reason; an ordinary event failure must not halt the scheduler, and remaining valid queued work continues. No claim of general recovery from fatal JVM errors. No Java changes or tests in this decision update.

D01–D16 confirmed. Static consistency review completed; see [V03.05 implementation and acceptance plan](V03.05-implementation-plan.md) for proposed implementation conventions, shared time coordination and EXP-01–09 (all PENDING). User approved the plan on 2026-12-14. I01 submitted: immutable event/region/map/catalog definitions, typed triggers/conditions/actions, immutable trigger facts, pure matcher, reference validation and JUnit sources. I01 CI run 49320194671 completed successfully at 4f39a0c28b9bfec8204d3d509737aa7f5c6c4c7a. I02 submitted: GameProgress, EventContext, EventScheduler and EventSchedulerTest. Scheduler supports FIFO/coalescing, repeat guards, settling, execution-time conditions, five actions, nonblocking timed/confirmation waits, prepare-before-commit transfer port, cancellation and bounded typed traces. I02 CI success (run 49321989129). I03 submitted: RuntimeCoordinator and RuntimeCoordinatorTest integrate actual GridMovement with the scheduler, shared elapsed-time slices, facing, interaction, lock gates, input clearing, prepared transfer and diagnostic reset. I03 CI succeeded at 2a802a9fab1e98c6d8745e6a0986379c59bc8a8a (run 49322664674; first run failed before input-route test correction). I04 submitted: EventFixtures, RpgNextGame coordinator integration, separate event HUD/region overlays, E/Space/O/J/L controls and fixture validation/round-trip tests. I04 CI succeeded at 0e9c59ba392d7c695e1c6c72b2958655ddd0b0da (run 49323938315). I05 source audit complete at that baseline (46 Java files, 61 source @Test methods, no lexical if/else violations or core libGDX imports). Supplemental test-only commit a8b972f covers NPC transfer exclusion, WAIT/arrival tie, locking matrix and actual coordinator reservation regression. Supplemental test CI succeeded (run 49325252469). [Concrete Windows acceptance procedures](V03.05-acceptance.md) archived; all EXP acceptance remains PENDING. No Windows desktop run or manual observation claimed.


### V03.05 EXP-01 acceptance — 2026-12-15

Status: PASS (16/16 user-reported manual checks, three groups: 5/5, 7/7, 4/4). Windows Git Bash HEAD `c0bc19b76f68b18870481b0589d87a2d086cb9be`; initial desktop screenshot confirmed large map, player (10,10), event HUD, empty active/queue/history, unlocked player, false flag and zero once/per-load records. Startup output showed the previously tracked native access, Unsafe and JNI warnings; no new uncached build or normal exit output was supplied. In SLOW, user confirmed no events before entering, no premature event while moving, walk_enter on arrival, walk_followup cancelled when condition false, no stationary repeat; internal movement without new event, LEAVE and reentry, entering separate overlap trigger, correct departure, decoration-layer independence and no stationary repeat. In NORMAL, user confirmed LEAVE, ENTER, internal movement and no stationary repeat. These are user confirmations, not independently measured timing or exact event-count logs; exactly-once overlap matching also covered by previously successful automated tests. No Java changes. EXP-02 next: restart to fresh large map (10,10), blocked facing, NPC interaction/participant locks, discrete confirmation and NPC movement. Final uncached build, normal exit and EXP-02–09 pending.

### V03.05 acceptance workflow adjustment — 2026-12-15

The user requested acceptance of the finished game rather than manually accepting individual small features. The proposed EXP-02 step-by-step user checklist is withdrawn as a mandatory next step. EXP-01 remains PASS; EXP-02–09 remain pending, with ordinary manual checks deferred to integrated product acceptance. Continue automated engineering verification and development toward a playable game; distinguish coverage from visual/product evidence and disclose genuine blockers. Final local uncached build/exit evidence has not been supplied for this baseline. AGENTS.md records the updated workflow. No implementation or test execution in this documentation change.
