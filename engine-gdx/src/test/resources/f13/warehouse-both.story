# Bundled full route, both investigations. Build a fresh temporary checkpoint.
checkpoint 08
map M05
flag investigation_open true
flag pharmacy_investigated true
flag dock_investigated true
flag warehouse_resolved false
party char_b true
actor shortknife true
actor club true

enter warehouse_battle warehouse_battle_both
drain
mode BATTLE
battle chapter_hired
battleDelta REWARD xp/char_a 12
battleDelta REWARD xp/char_b 12
battleDelta REWARD silver 0
flag warehouse_resolved false
drain
complete warehouse_battle_both
flag warehouse_resolved true
flag copper_token_acquired true
flag compensation_held true
actor shortknife false
actor club false
saveReload
map M05
flag warehouse_resolved true
flag copper_token_acquired true
flag compensation_held true
mode EXPLORING
