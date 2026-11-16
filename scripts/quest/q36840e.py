# 36840 [Ren] Pressed Plum Blossoms - end (3rd job)
REN = 3006670
MAPLE_ADMINISTRATOR = 9010000
REN_3RD_JOB = 16111
HEART_ON_THE_WIND = 1143456
SILVER_SWORD_EMBLEM = 1190564
HEART_ON_THE_WIND_QUEST = 36852

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face7##fc0xFFbfbfbf#(It should be somewhere around here...)")
sm.sendSay("#face7#...")
sm.sendSay("#face7##fc0xFFbfbfbf#(Ah. Here it is.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(This reminds me of the first time I held a sword in my hands... These are all the techniques my master wanted to teach me.)")
sm.sendSay("#face11##fc0xFFbfbfbf#(I remember the hilt of his blade catching the light as he passed by on the street. He never told me why he turned around to speak to me...)")
sm.sendSay("#face11##fc0xFFbfbfbf#(But my master was sick. And when he didn't have time to teach me everything he knew, he entrusted me with the secret manual of his sword techniques. He begged me not to let the Plum Blossom Sword die with him, even though we were little more than strangers...)")
sm.sendSay("#face11##fc0xFFbfbfbf#(And when I learned everything I could from the manual, I hid it here, so that someone could discover it if I died before finding a student of my own...)")
sm.sendSay("#face11##fc0xFFbfbfbf#(Master... I didn't know you well, but the strength you gave me helped me survive. I'll find a student someday...and, until then, I'll leave this manual somewhere a little more...noticeable. It's been here for a long time.)")
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
sm.sendSay("#face7##fc0xFFbfbfbf#(The Plum Blossom sword techniques burst from the manual's pages as you read, each carrying their own memory... You remember practicing the basic techniques with your master...and honing the advanced techniques in your travels with Saya. For the space of a breath, you can feel them standing there with you, smiling. But you finish reading, and the moment passes.)")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face7##fc0xFFbfbfbf#(...I was right. I can combine the Plum Blossom sword techniques with the power Saya gave me...)")
sm.lockInGameUI(True, False)
sm.jobAdvance(REN_3RD_JOB)
sm.giveItem(HEART_ON_THE_WIND)
sm.giveAndEquip(SILVER_SWORD_EMBLEM)
sm.completeQuest(parentID)
sm.completeQuestNoRewards(HEART_ON_THE_WIND_QUEST)
sm.sendDelay(1500)
sm.lockInGameUI(False)
sm.sendNext("#face7##fc0xFFbfbfbf#(Saya... We were always stronger together.)")
sm.warp(sm.getReturnField())
sm.dispose()
