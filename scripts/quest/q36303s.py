# 36303 Sugar's Request - Sugar, Snail Park
BOX_CLOSEABLE = 36
SUGAR = 1541022

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendNext("#face1#You said you've never caught a snail, right? Well, I bet you could totally do it!")
if sm.sendAskAccept2("#face0#Just try to hunt the #bsnails#k right around here, and get #b5 snail shells#k."):
    sm.sendNext("#face2#Thanks, #h0#!")
    sm.startQuest(parentID)
    sm.avatarOriented("UI/tutorial.img/4")
    sm.invokeAfterDelay(3000, "avatarOriented", "UI/tutorial.img/5")
sm.dispose()
