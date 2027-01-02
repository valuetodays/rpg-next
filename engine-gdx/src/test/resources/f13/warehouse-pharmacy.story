# pharmacy investigation route. Start a new game, without checkpoint 08.
map M01
party char_b false
door pharmacy_door M03 player
actor liuqinghe true
region patient_area patient_scene
drain
complete patient_scene
flag child_helped true
actor liuqinghe false
saveReload
door exit_to_m01 M01 from_pharmacy
door inn_door M02 player
talk innkeeper night_scene
drain
flag night_scene_done true
talk xuyan xuyan_interview
drain
map M03
flag investigation_open true
party char_b true
region pharmacy_counter pharmacy_evidence_before
drain
complete pharmacy_evidence_before
door exit_to_m01 M01 from_pharmacy
door east_exit M04 player
door warehouse_door M05 player
saveReload
map M05
flag investigation_open true
flag pharmacy_investigated true
flag dock_investigated false
flag warehouse_resolved false
party char_b true
actor shortknife true
actor club true

enter warehouse_battle warehouse_battle_pharmacy
drain
mode BATTLE
battle chapter_hired
battleDelta REWARD xp/char_a 12
battleDelta REWARD xp/char_b 12
battleDelta REWARD silver 0
flag warehouse_resolved false
drain
complete warehouse_battle_pharmacy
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
complete warehouse_battle_pharmacy
actor shortknife false
actor club false
flag pharmacy_investigated true
flag dock_investigated false
