# First-visit route in the bundled v22. Each interaction must select the named event.
map M01
party char_b false
door pharmacy_door M03 player
actor liuqinghe true
scan
region patient_area patient_scene
drain
complete patient_scene
flag child_helped true
actor liuqinghe false
saveReload
door exit_to_m01 M01 from_pharmacy
door inn_door M02 player
scan
talk innkeeper night_scene
drain
flag night_scene_done true
talk xuyan xuyan_interview
drain
map M03
flag investigation_open true
party char_b true
door exit_to_m01 M01 from_pharmacy
talk kite_child kite_child_request
drain
flag paper_kite_requested true
door east_exit M04 player
region kite_tree kite_tree
drain
battle kite_robbery
drain
flag paper_kite_taken true
actor kite_thug false
task kite ACTIVE
saveReload
flag paper_kite_taken true
mode EXPLORING
