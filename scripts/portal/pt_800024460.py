# Old Memories : Fourth Memory -> Old Memories : Lost Memory
THIRD_MEMORY = 58777
CUCUMBER = 4034868
BOX = 37
ACOLYTE = 9111035
STARVING_KAPPA = 9111037
LOST_MEMORY = 800024004

if sm.hasQuestCompleted(THIRD_MEMORY):
    sm.dispose()
sm.completeQuestNoCheck(THIRD_MEMORY)
sm.consumeItem(CUCUMBER, sm.getQuantityOfItem(CUCUMBER))
sm.lockInGameUI(True, False)
starving_kappa = sm.sendNpcController(STARVING_KAPPA, 1055, -60)
sm.showNpcSpecialActionByObjectId(starving_kappa, "summon", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(2000)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(STARVING_KAPPA)
sm.sendNext("#face0#...Please, help me...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ACOLYTE)
sm.sendSay("#face0#What's wrong?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(STARVING_KAPPA)
sm.sendSay("#face0#...I haven't eaten in almost five days... The Humans have dug up all the food in the forest...")
sm.sendDelay(3000)
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/noSpeak")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ACOLYTE)
sm.sendNext("#face0#(These cucumbers are for the rite, but... I was taught that life is more important than anything!)")
sm.forcedMove(True, 50)
sm.sendDelay(1500)
sm.sendNext("#face0#Here, Kappa. Eat this.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(starving_kappa, False)
sm.lockInGameUI(False, True)
sm.warp(LOST_MEMORY)
sm.dispose()
