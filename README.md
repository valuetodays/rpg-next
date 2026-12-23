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
- Gradle Wrapper (downloads Gradle 9.9.4 automatically)

Build and test: `./gradlew clean test build`

Run playable Chapter 01 (temporary blockout art): `./gradlew :launcher-desktop:run`

Run engineering diagnostics (V03.05): `./gradlew :launcher-desktop:run --args=--diagnostics`

Normal mode: Enter starts a short optional rain-night opening cinematic before the unchanged M01 opening; Enter/Space/Esc skips it. L/A loads an existing save without replaying the intro. Arrows move, touch a rotating six-pointed star to transfer maps or trigger the chapter ending, E interacts with NPCs and investigation/shop points, Space/Enter/E advances dialogue, Esc pauses, N restarts from pause, Q exits from menus. Windows installed Chinese font required; no system font distributed.

The desktop prototype currently exercises V02 coordinates/camera and V03.01 map layers (accepted), and V03.02 ground-anchor Y-sorting (accepted), plus V03.03 grid collision (accepted). V03.04 smooth grid movement (accepted: all eight experiments, 14 timing scenarios, final uncached Windows build and successful desktop run/exit). V03.05 map events and triggers is under implementation (D01–D16 confirmed; I01 CI success, I02/I03 CI success; I04 CI success; I05 source review complete; EXP-01 PASS, EXP-02–09 pending). Arrows tap to move one tile or hold for continuous movement, TAB switches maps, C toggles camera follow, WASD moves free camera, 1–4 toggle world layers, G/5 toggles HUD, H changes HUD layout, V toggles diagnostics, Y switches dynamic/fixed entity sorting, and B switches tree visual height, X toggles collision diagnostics, N attempts a one-tile move of the active test NPC, and M switches NORMAL (200ms) / SLOW (2000ms) per tile. J switches movement/event HUD (and event region overlay when V diagnostics are on), E interacts, Space confirms, O selects NPC, L arms a single transfer-preparation failure in event HUD. It is a technical experiment, not game content.

See [design baseline](docs/design/README.md), [research index](docs/research/README.md), and [progress](docs/PROGRESS.md).

Current Chapter 01 engineering handoff: [engine completion and next steps](docs/design/chapter-01-engine-handoff.md). This is the current continuation entry point; historical experiment milestones above are not the latest product status.

Debug HUD uses Windows DPI-aware logical layout; PgUp/PgDn pages diagnostics when the window is too small. Maximum-width layout uses two columns. V02.09 HUD correction passed seven manual regression checks at Windows 200% scaling; other deferred DPI/4K coverage remains open.

Product direction: [V1.0 product roadmap (proposed)](docs/design/V1.0-product-roadmap.md). Internal engineering milestones prioritize an integrated playable game, with user acceptance at product level.

P01 normal-mode story and objective text are defined in `engine-core/src/main/resources/content/prologue.properties` (strict UTF-8 key=value, not Java Properties escape syntax). The legacy prologue remains a regression fixture; the normal game now uses the five Chapter 01 Tiled maps and chapter-01-map-content.properties.

P02 candidate encounter: after the trail NPC conversation, contact the visible opponent. Battle keys: 1 attack, 2 damage skill (if affordable), 3 defend, Enter/Space acknowledge the result. Victory retains hero HP/MP and records experience/silver; defeat returns to title. Initial single-hero battle and placeholder art; full party, leveling and save/load are later milestones.

P03 battle controls supersede the P02 shortcuts: Up/Down cycle command and target options; Enter/Space selects each character's command, then confirms the full round; Esc undoes a selection. Two candidate companions may join via story after the first encounter. Actual Windows presentation still pending.

P03 candidate complete route adds the old temple courtyard and shrine, final boss and ending. Pause S saves, L loads manual, A loads auto from title/pause; files under `~/.rpg-next/saves`. Auto and manual are separate. Save only at stable map boundaries. This is a provisional short route with placeholder presentation, not V1.0 release.

P04 begins with original procedural pixel-art scene and role textures. Art mapping: `engine-gdx/src/main/resources/content/story-art.properties`; provenance: `ASSET-LICENSES.md`. Current presentation remains a candidate, not final visual acceptance.

Battle presentation now plays resolved actions in sequence. Space skips the current round's playback; press Enter/Space again separately to choose/confirm or acknowledge results. No gameplay changes are driven by playback time.

P04 audio: original synthesized music and effects, M toggles mute in all normal game modes. No external samples. Audio failure disables sound without ending the game. Temporary generated WAV files are cleaned on normal exit.

## P05 Windows x64 candidate

Build with JDK 25 on Windows x64: `pwsh -File tools/package-windows.ps1`. Native portable app image and ZIP with embedded runtime under `launcher-desktop/build/windows-candidate/`. GitHub CI uploads ZIP and SHA-256 after mandatory native-launcher self-check; a separate real desktop smoke is attempted and must be interpreted separately. See [player instructions](docs/release/PLAYER-README.md). Candidate, not signed or approved final release; installed Chinese font still required.

P05 candidate archive validation additionally extracts the actual ZIP to a path with spaces and Chinese characters and repeats the native self-check. See [consolidated RC1 player acceptance](docs/release/RC1-acceptance.md); engineering checks are not individual user gates.

RC2 first feedback increment: item attributes and equipment comparison, unified Esc game menu, removed I exploration shortcut. See [feedback and implementation decisions](docs/design/RC2-feedback.md). Current downloaded RC1 remains unchanged; next build pending.

Current acceptance: use `main` directly (`git pull --ff-only`, then `./gradlew :launcher-desktop:run` with JDK 25). Push/PR CI builds and tests only. Windows candidate packaging is available through manual CI workflow dispatch, deferred until requested. No RC2 package is planned during this feedback round; Chinese path compatibility remains unresolved.


### External content (D23.01–D23.02A)

Export the bundled content template to a new directory (parent must exist):

`./gradlew :launcher-desktop:run --args="--export-content=game-content"`

Start with that complete directory (path is relative to the application's working directory, or use an absolute path):

`./gradlew :launcher-desktop:run --args="--content-dir=game-content"`

Omit the option to use bundled content. An explicitly selected invalid directory is rejected, never silently mixed with bundled files. Close the game before editing or replacing content. See [content pack design](docs/design/external-content-pack.md) for compatibility and current limitations (normal-game map tiles now use the actual TMJ/TSJ/PNG atlas; actor images and pose art remain temporary/procedural; desktop distribution integration pending).

Latest verified code baseline: `72d0be46f11f4c9ba5922fabd5c0ab4abafcefa2`, [CI #179 / 49852502545 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49852502545). Build/tests only; packaging and desktop smoke skipped. Next D23.02B external actor sprites and animation frames, then D23.03 distribution/rollback and D24 consolidated Chapter 01 acceptance. See the [current handoff](docs/design/chapter-01-engine-handoff.md).


### Versioned content installation (D23.03A)

The normal packaged launcher selects `game-content/active.txt` beside the executable, pointing to a complete `versions/<revision>/` directory. During development, explicitly pass `--content-home=PATH` with `--init-content`, `--install-content=PATH`, or `--activate-content=REV`. Close the game before publishing, retain old versions, back up saves, then restart. See [external content pack design](docs/design/external-content-pack.md). Ordinary CI exercises content update/rollback using identical built JARs; native package validation remains separate and is not triggered by a push.

D23.03A verified: [CI #183](https://github.com/valuetodays/rpg-next/actions/runs/49855373504). A separate engineering-only native launcher experiment now checks content update/rollback with an unchanged EXE/app image and an unrelated working directory. It creates no player ZIP or RC2. Native experiment CI and actual desktop acceptance remain separate evidence.

D23 native content update/rollback verified by [CI #185](https://github.com/valuetodays/rpg-next/actions/runs/49857536421). Current stage: [D24 Chapter 01 consolidated acceptance](docs/release/chapter-01-acceptance.md). Native engineering success is not actual desktop or final player acceptance. No RC2 release.

D24.01 verified: [CI #186 / 49858739556](https://github.com/valuetodays/rpg-next/actions/runs/49858739556), code/test baseline `836137873e03a417dc4f08d78b7e78b8cdeb45f6`. Installed external content completes Chapter 01 and ending save/restore in the automated playthrough; native update/rollback regression also passed. Next D24.02 actual desktop engineering evidence; D24.03 player acceptance pending. No RC2 release.

### Content authoring — D24.09

Read the [engine instruction reference](docs/design/engine-instruction-reference.md) before editing events, and the [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md) for current scope. The reference covers 27 actions, 7 conditions and 5 triggers; it supersedes historical instruction counts, not runtime behavior. PR #9 / CI #218 passed. Chapter 02 and RC2 remain paused until the appropriate product decisions and first-chapter production/acceptance. Temporary art and effects are not final assets.

### Chapter 01 classified rule content

The default content pack `chapter-01-classified-v3` declares `content/skills.json`, `content/growth.json`, `content/items.json`, and `content/encounters.json` in its manifest. Edit these JSON files in the exported pack for rule-content updates; the existing map/event and art files retain their roles. The old `content/prologue.properties` resource is a legacy compatibility/scenario baseline, not the new production editing target. The current engine still loads old manifests. See [classified JSON format](docs/design/d25-05c1-classified-rules.md) and [production migration](docs/design/d25-05c2-production-json.md).
