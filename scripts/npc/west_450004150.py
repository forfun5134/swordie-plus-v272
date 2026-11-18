# Lucid phase 1 Gate (all difficulties): back to the entrance, the map's return field
LUCID_ENTRANCE = 450004000
BOX_FLIP_CLOSEABLE = 56

if sm.hasMobsInField():
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP_CLOSEABLE)
    sm.setColor(1)
    question = "This area is dangerous. Would you like to forfeit the battle and exit?"
else:
    question = "Would you like to leave?"
if sm.sendAskYesNo(question):
    sm.warpInstanceOut(LUCID_ENTRANCE)
sm.dispose()
