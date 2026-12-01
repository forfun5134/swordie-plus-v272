# Reality (9063989), Folds of the Mind (993301702): back to where the player was before Specter Blast, as GMS v272
# (GMS: AskYesNo, speaker type 3, param 2, then the map the player came from).
HUB = 993301700

sm.setSpeakerType(3)
sm.setParam(2)
sm.setColor(0)
if sm.sendAskYesNo("Return to your previous location now?"):
    back = sm.getReturnField()
    sm.warp(back if back > 0 else HUB, 0)
sm.dispose()
