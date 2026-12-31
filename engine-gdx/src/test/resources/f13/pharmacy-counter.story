# Before optional pharmacy investigation, accept the medicine errand.
checkpoint 04
map M03
flag pharmacy_investigated false
door exit_to_m01 M01 from_pharmacy
talk q02_customer q02_start
drain
door pharmacy_door M03 player

# Same origin, different targets. Only the upper tile is in both counter regions.
faceAt 11 8 RIGHT
frontCheck REGION q02_confirm,q02_deliver q02_confirm
faceAt 11 8 UP
saveReload
frontCheck REGION q02_confirm,q02_deliver q02_confirm
dispatchHere q02_confirm:COMPLETED,q02_deliver:CANCELLED
flag q02_confirmed true
flag pharmacy_investigated false

door exit_to_m01 M01 from_pharmacy
talk net_mender q02_clue
drain
door east_exit M04 player
region q02_herb q02_collect
drain
door west_exit M01 from_m04
door pharmacy_door M03 player
faceAt 11 7 UP
frontCheck REGION q02_confirm,q02_deliver q02_deliver
dispatchHere q02_deliver:COMPLETED
flag q02_delivered true
door exit_to_m01 M01 from_pharmacy
talk q02_customer q02_thanks
drain
saveReload
flag q02_thanked true
flag pharmacy_investigated false
