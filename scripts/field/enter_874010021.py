# 874010021 (874010021) - Kanna story scene
BOX = 37
ONI = 9402434
BOX_FLIP = 57
KANNA_SUMMON_ONI = 68570
MORI_MOTONARI = 9402394
BOX_CLOSEABLE = 36
MOURI_MOTONARI = 9401182
KANNA = 9131016
MORI_SOLDIER = 9402401
KANNA_FULL_ON_ATTACK = 68535
NEXT_FIELD = 874010500
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ONI)
sm.sendNext("#face2##fs24#Ayanokouji Kanna!!!\r\nHow dare you cut off our communion so suddenly! I thought you were dead!")
sm.sendSay("#face6#You promised that we'd have fun fighting together!\r\nDo you know how long I've been waiting?! I've been bored out of my mind!")
sm.setParam(BOX_FLIP)
sm.sendSay("#bYou haven't changed a bit, Oni. What a relief.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ONI)
sm.sendSay("#face6#It's not a relief at all! Didn't you hear me say I was bored?!!!\r\n...Hm? Hang on...")
sm.sendSay("#face2##fs24#Kanna... Why is your #bmana#k so weak?!!!")
sm.sendSay("#face2#And this world... It isn't #bHinomaru#k, is it? The flow of #bmana#k is...different somehow.")
sm.setParam(BOX_FLIP)
sm.sendNext("#bThat's right. This is another world...another dimension, even.\r\n\r\n#L0##b Tell her what happened at Honnou-ji Temple.#l")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ONI)
sm.sendNext("#face5#Oh... I see... ")
sm.sendSay("#face1#Hehehe... HAHAHA! So...the first one you summoned after regaining your mana was ME!!!")
sm.sendSay("#face1#Kanna! I knew you knew I was the strongest! \r\n#bTengu#k...#bOrochi#k... They've got nothing on me! Ahahaha!!!")
sm.sendSay("#face1#Good! I can't wait to rub it in their faces! \r\nWe've got to get you strong again so I can!")
sm.setParam(BOX_FLIP)
sm.sendSay("Thank you, Oni. \r\nFor answering my call...and for worrying about me.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ONI)
sm.sendSay("#face4#Hmph! You know how hard it is to find a good summoner?\r\nSo don't go dying on me, Kanna.")
sm.setParam(BOX_FLIP)
sm.sendSay("Don't worry. I won't.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ONI)
sm.sendSay("#face6#Ugh... Your voice so weak now! \r\nStop talking and focus on recovering first!")
sm.sendSay("#face1#Anyway, speaking of strange worlds... I can't wait to see how many powerful enemies there will be!")
sm.sendSay("#face1##fs24#I'll make this world tremble in fear at the very mention of my name! Ahahaha!!!")
sm.completeQuestNoRewards(KANNA_SUMMON_ONI)
sm.systemMessage("Use the [Commune] skill to speak with Oni.")
sm.setSpeakerType(4)
sm.setSpeakerID(MORI_MOTONARI)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(MOURI_MOTONARI)
if not sm.sendAskYesNo("#face0#I'll order the charge as soon as you're ready. Are you ready?"):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendNext("#face1#Yes, I'm ready.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(MOURI_MOTONARI)
sm.sendSay("#face2#Good. Troops, advance to #rHonnou-ji#k!")
sm.playSound("Sound/PL_Sound2.img/victoryshout", 100)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(MORI_SOLDIER)
sm.sendSay("#face0#RAHHHHH!")
sm.startQuestNoCheck(KANNA_FULL_ON_ATTACK)
sm.warpInstanceIn(NEXT_FIELD, 0)
sm.dispose()
