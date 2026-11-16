# 32164 [Riena Strait] Wood That's Good 1 - start
LUMBER = 4030022
HELMSMAN_TANYA = 1510006

if not sm.canHold(LUMBER):
    sm.sendSayOkay("Captain, let's make some space for all this lumber we're retrieving!")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(5)
sm.setInnerOverrideSpeakerTemplateID(HELMSMAN_TANYA)
sm.sendNext("Captain! I found some lumber!\r\n\r\n#i4030022##b#t4030022#")
sm.giveItem(LUMBER)
sm.startQuestNoCheck(parentID)
sm.dispose()
