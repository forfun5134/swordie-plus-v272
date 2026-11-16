# Maplayer One Effect Coupon (2833660)
MAPLE_ADMINISTRATOR = 9010000
MAPLAYER_ONE_EFFECT = 5010502

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("Are you sure you want the following item now?\r\n\r\n#b#e#i5010502:# #t5010502:#\r\n") and sm.canHold(MAPLAYER_ONE_EFFECT):
    sm.consumeItem()
    sm.giveItem(MAPLAYER_ONE_EFFECT)
sm.dispose()
