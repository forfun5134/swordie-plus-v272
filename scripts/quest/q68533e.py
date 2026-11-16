# 68533 [Kanna] Powerless - end
BOX = 37
YAMANAKA_YUKIMORI = 9401186
LEVELS = 2

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face1#Nice.")
sm.sendSay("#face1#We better let the #bprincess#k know you're back. Follow me to the #bSengoku Warrior#k camp just over the hill!")
sm.completeQuestNoRewards(parentID)
sm.addLevel(LEVELS)
sm.dispose()
