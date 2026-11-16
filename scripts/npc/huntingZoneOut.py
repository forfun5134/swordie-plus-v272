# Mystic Gate (9073013) | the hunting zones and the Silent Crusade test room: the way out
MYSTIC_GATE = 9073013
BASTILLE = 9073003
NPC_BOX = 4
HENESYS = 100000000
NO_MAP = 999999999

sm.setSpeakerType(4)
sm.setSpeakerID(MYSTIC_GATE)
sm.setParam(NPC_BOX)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(BASTILLE)
if sm.sendAskYesNo("Do you want to leave?"):
    target = sm.getField().getInfo().getReturnMap()
    if target <= 0 or target >= NO_MAP or target == sm.getFieldID():
        target = HENESYS
    sm.warpInstanceOut(target)
sm.dispose()
