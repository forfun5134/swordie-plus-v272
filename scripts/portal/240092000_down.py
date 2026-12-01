# Top of Chino's Station (240092000), pt_down: Chino's elevator down. GMS 272.3 capture Stone-Colossus-Rides
# (2026-11-24): the top's Chino asks; yes takes you to Chino's Lift: The Road Down (240091601), whose 5-second time limit
# (Map.wz) ends at Chino's Station. No mount, no UI lock.
CHINO_TOP = 2210005

sm.setSpeakerType(8)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(CHINO_TOP)
if sm.sendAskYesNo("You want to go back down?"):
    sm.warpInstanceIn(240091601, 0) # Chino's Lift: The Road Down
    sm.setInstanceTime(5, 240091500)
sm.dispose()
