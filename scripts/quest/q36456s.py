# 36456 Physical Training - Kiku, Knights Test Site 2: three Training Tinos come at you when you accept
MOB = 8645270
MOB_Y = 80
MOB_SPOTS = (-330, -230, 160)
BOX_CLOSEABLE = 36
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Now, after that academic exercise, you might want to move around a bit. That's why our next test is a test of strength.")
sm.sendSay("#face0#Not just moving from one point to another, mind you. This time, you'll have monsters to deal with.")
sm.sendSay("#face0#Use the attack key to defeat the monsters. Anyone not comfortable with fighting real live monsters is free to leave right now.")
if sm.sendAskAccept2("#face0#For everyone else, defeat the monsters and report back here."):
    sm.startQuest(parentID)
    sm.avatarOriented("UI/tutorial.img/4")
    for x in MOB_SPOTS:
        sm.spawnMob(MOB, x, MOB_Y, False)
sm.dispose()
