# Akechi's reward altar (876005000): leave to the Ritual Altar
BOX_FLIP_CLOSEABLE = 56
RITUAL_ALTAR = 874004000

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setColor(1)
if sm.sendAskYesNo("This area is dangerous. Would you like to forfeit the battle and exit?"):
    sm.systemMessage("Moving to 'Ritual Altar Entrance'.")
    sm.warpInstanceOut(RITUAL_ALTAR)
sm.dispose()
