# 58763 [Mushroom Shrine Tales] The Unusual Technique - start
BOX_FLIP = 57
BOX = 37
IZUNA = 9111007

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Hey Izuna, where can I find some rocks?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendSay("#face0#Are you serious? There's rocks all around you.")
sm.setParam(BOX_FLIP)
sm.sendSay("No, no. I mean like, flat rocks that won't stab your feet and are big enough for training.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendSay("#face0#You're totally out of your depth aren't you... Well, there's a place to the right of here that's got piles of rocks like that, but you might not like it...")
sm.lockInGameUI(True, False)
sm.sendDelay(3000)
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
sm.setParam(BOX_FLIP)
sm.sendNext("Thanks! I'll be back soon!")
sm.startQuest(parentID)
sm.dispose()
