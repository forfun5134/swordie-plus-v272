# 36844 [Ren] With Open Eyes - end (4th job)
REN = 3006670
REN_4TH_JOB = 16112
TWO_SWORDS_AS_ONE = 1143457
TWO_SWORDS_AS_ONE_QUEST = 36853
VIOLET_IMUGI_GEM = 1354043
GOLD_SWORD_EMBLEM = 1190565

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face7##fc0xFFbfbfbf#(The path others have traveled... Or a path suited to me...)")
sm.sendSay("#face7##fc0xFFbfbfbf#(I understand now. I know all of the Plum Blossom techniques my master left me...but to truly master the Plum Blossom Sword, I have to develop my own techniques.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(My sword is my heart. And just as I wield both the Plum Blossom Sword and the power of an imugi, my sword was sharpened by every decision I've made, and every step I've taken.)")
sm.sendSay("#face7#...")
sm.lockInGameUI(True, False)
sm.jobAdvance(REN_4TH_JOB)
sm.giveItem(TWO_SWORDS_AS_ONE)
sm.giveAndEquip(VIOLET_IMUGI_GEM)
sm.giveAndEquip(GOLD_SWORD_EMBLEM)
sm.completeQuest(parentID)
sm.completeQuestNoRewards(TWO_SWORDS_AS_ONE_QUEST)
sm.sendDelay(1500)
sm.lockInGameUI(False)
sm.setParam(37)
sm.sendNext("#face7##fc0xFFbfbfbf#(Saya... I know how to use your power now. Or rather, our power--yours and mine.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(And I know the techniques I want to create.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(I'll focus on mastering them...and soaring higher than I ever have before.)")
sm.warp(sm.getReturnField())
sm.dispose()
