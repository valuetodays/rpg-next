# P04 — presentation and content plan

Baseline: P03 `2be2e63`, successful CI 49570380185. P03 is a four-map short route, not a measured 30–60 minute release.

## Visual direction (candidate)

Top-down 2D Chinese wuxia, original muted earth/jade tones, 32px tile, 32×64 actor sprite with feet anchored to logical occupancy; crisp nearest-filtered pixel art. Scene palettes: village warm earth, mountain trail muted green, old temple courtyard grey stone, shrine darker stone. Visual metadata separate from gameplay content. Do not change collision, event triggers or save IDs to improve art. Prefer legal consistent assets; original procedural pixel textures form a low-risk first implementation, not an assertion that final art quality is achieved. Evaluate licensed replacement packs before investing in large custom pipelines.

## Internal work order

1. P04.01: scene palette/texture and four-direction walk animation, role art, portal/chest and battle portraits; reference validation and deterministic animation tests.
2. P04.02: battle presentation (action replay with time-based cues, readable resource/status and command panels), transitions, dialogue and menu readability; verify rules remain independent of playback.
3. P04.03: content quality (expand maps and story, coherent foreshadowing and rescue payoff, optional side quest, recovery options, balance and route/reachability checks).
4. P04.04: audio, effects, licensing, coverage and integrated acceptance candidate. Evaluate actual duration and desktop output; do not claim visual approval or performance without evidence.
5. P05: packaging, offline installation, consolidated product acceptance.

No incremental manual user gates. Known gaps: visual output not observed by this environment; no measured duration; no formal art/audio selection; current character art procedural and simple; current maps share small geometry and need broader content. Keep all P03 automated scenarios running.

## P04.02 implementation evidence

P04.01 CI 49571221051 passed. First battle playback increment adds immutable post-action views and a .72s/action visual clock (.32s impact), sequential HP/MP feedback, lunge/highlight, fallen state, Space skip, and .24s scene reveal. Gameplay resolves before playback; no frame-driven mutations. Headless tests validate state/timing/skip; GL output unobserved and latest CI pending. UI polish and content expansion remain pending.

## P04.03 first content increment

P04.02 CI 49572042263 passed. Five maps including optional bamboo side route, quest dialogue, permanent side encounter and one-time reward, free recovery points in village and courtyard. Original main route unchanged and existing full-route regression retained. New optional route scenario covers save/reload and recovery. No measured 30–60 minute experience; story depth, map traversal and balancing still need further work. Latest CI pending.

P04.03 second increment: side/recovery CI 49572748118 success. Mandatory cellar investigation (six maps total) connects foreshadowing, ledger evidence and final boss motive. Added encounter and free rest, revised full route scenario and static map connectivity audit. No measured duration or visual evidence; CI pending.

## P04.04 first audio increment

Cellar CI 49574087792 passed. Six original short looping tracks and eleven procedural effects, music routing, M mute and impact-synchronized cues, graceful audio disable and lifecycle cleanup. Source/provenance documented, deterministic PCM and timing tests. Latest CI pending; actual audio/visual quality, duration and balance remain unmeasured.

## P04.04 quality increment

Audio CI 49575535109 passed. Added investigation visibility and eight deterministic no-grinding combat cases, basic/tactical, with/without optional route and rewarded gear. Candidate boss HP/attack/speed raised to 100/16/11. Full story scenario also asserts marker visibility before/after eligible investigation. CI pending. Balance assertions require observed success, not a human play-duration estimate. Final desktop quality remains unverified.
