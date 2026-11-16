# Maple Gift (2830101)
MAPLE_ADMINISTRATOR = 9010000
REWARDS = (1143615, 2740233, 2833660, 2833661)

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("Are you sure you want the following item now?\r\n\r\n#b#e#i1143615:# #t1143615:#\r\n\r\n\r\n#b#e#i2740233:# #t2740233:#\r\n\r\n\r\n#b#e#i2833660:# #t2833660:#\r\n\r\n\r\n#b#e#i2833661:# #t2833661:#\r\n"):
    if all(sm.canHold(item) for item in REWARDS):
        sm.consumeItem()
        for item in REWARDS:
            sm.giveItem(item)
sm.dispose()
