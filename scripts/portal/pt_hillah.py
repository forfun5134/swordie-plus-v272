# Hilla out portal
NORMAL_HILLA_TOWER = 262030300
HILLA_TOWER_ENTRANCE = 262030000
AZWAN_REFUGE_ZONE = 262000000
MEDINA_NORMAL = 2184001
MEDINA_HARD = 2183001

if sm.getFieldID() == NORMAL_HILLA_TOWER:
    sm.setSpeakerID(MEDINA_NORMAL)
    if sm.sendAskYesNo("Would you like to finish the challenge and leave?"):
        sm.warpInstanceOut(HILLA_TOWER_ENTRANCE, 0)
else:
    sm.setSpeakerID(MEDINA_HARD)
    if sm.sendAskYesNo("Would you like to leave the boss fight?"):
        sm.warpInstanceOut(AZWAN_REFUGE_ZONE, 0)
