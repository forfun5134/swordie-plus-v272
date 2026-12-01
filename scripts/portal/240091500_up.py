# Chino's Station (240091500), pt_up: Chino's elevator up. GMS 272.3 capture Stone-Colossus-Rides (2026-11-24): Chino
# asks; yes takes you to Chino's Lift: The Road Up (240091600), whose 5-second time limit (Map.wz) ends at the Top of
# Chino's Station. No mount, no UI lock. Who may ride (here: once Wanderin' the Colossus is started) and what Chino says
# to anyone else aren't captured.
CHINO = 2210004
WANDERIN = 31342

if sm.hasQuest(WANDERIN) or sm.hasQuestCompleted(WANDERIN):
    sm.setSpeakerType(8)
    sm.setParam(4)
    sm.setInnerOverrideSpeakerTemplateID(CHINO)
    if sm.sendAskYesNo("You want to go higher, don't you?"):
        sm.warpInstanceIn(240091600, 0) # Chino's Lift: The Road Up
        sm.setInstanceTime(5, 240092000)
sm.dispose()
