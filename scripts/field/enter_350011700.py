# Verne Mine : Night Sky (350011700): the Black Heaven Operation 10 Boogies report to Empress Cygnus
BOX = 37
DOLPI = 1540503
LEPI = 1540504
GUPI = 1540502
TEN_BOOGIES = 33137
EMPRESS_ROOM = 350012000
BLACK_HEAVEN_BOARDING = 33151

if sm.hasQuestCompleted(TEN_BOOGIES) or sm.getQuestEx(BLACK_HEAVEN_BOARDING, "onBoard") != "1":
    sm.dispose()
sm.lockInGameUI(True, False)
sm.moveCamera(False, 0, -43, 25)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1400)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(DOLPI)
sm.sendNext("Whew, that was close... What did we see?")
sm.setInnerOverrideSpeakerTemplateID(LEPI)
sm.sendSay("A big pulverizer... Countless robot soldiers...")
sm.setInnerOverrideSpeakerTemplateID(GUPI)
sm.sendSay("That's not all. There was #rsomething worse#k.")
sm.sendDelay(1000)
sm.setInnerOverrideSpeakerTemplateID(LEPI)
sm.sendNext("...Let's return to Empress Cygnus.")
sm.sendDelay(1500)
sm.completeQuestNoCheck(TEN_BOOGIES)
sm.sendDelay(3200)
sm.playExclSoundWithDownBGM("Field.img/masteryBook/EnchantSuccess", 100)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(EMPRESS_ROOM)
sm.dispose()
