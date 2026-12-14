# V03 — Map layers and exploration

Status: V03.01 implementation submitted for verification; no visual acceptance yet.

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

Controls: arrows move one tile; TAB switches maps and centers player as before; C toggles camera follow; WASD moves free camera; G or 5 toggles UI; H toggles overlay/reserved layout; 1 ground, 2 decoration, 3 entities, 4 foreground; F1 toggles diagnostic grid, labels, mouse highlight and crosshair separately. The layer switches affect visibility only. G/5 also retains the existing viewport layout behavior.

### Acceptance (all pending)

| ID | Criterion | Evidence |
|---|---|---|
| A01 | Ground below tan road; road below player/entities; purple foreground covers overlapping player; HUD above world | At initial spawn press 4 off/on, inspect green player. Move right once onto orange NPC: player covers overlapping NPC. |
| A02 | Each layer independently toggles | Press 1,2,3,4,5 one at a time off/on; F1 can hide diagnostic overlays for clarity. Restore all layers. |
| A03 | Layer toggles do not change player tile/world coordinates | Compare HUD before/after 1–4; hide/show HUD; move while entities hidden and restore. |
| A04 | Camera follow/free camera preserved | Move player; C then WASD; compare world coordinates, restore C. |
| A05 | Large/small map switch preserved | TAB both ways, confirm small map centered and overlap fixture visible near center. |
| A06 | Resize, maximize, mouse conversion preserved | Resize/restore, F1 on, hover tiles outside HUD; compare labels, HUD mouse tile. |
| A07 | Overlay/reserved/hidden HUD preserved | H and G/5; observe square tiles, layout, world coordinate stability. |
| A08 | Build, tests, normal exit | Record HEAD, run clean test build with --no-build-cache, launch and exit normally. |

Automated tests cover TileMap dimensions and half-open bounds, invalid grid sizes, immutable in-bounds presentation fixtures, and intended overlap geometry. They do not verify OpenGL drawing or user-visible occlusion; that requires manual acceptance. V02 WorldGeometryTest remains unchanged. No automated or manual result claimed before execution.
