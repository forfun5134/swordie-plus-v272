# 36543 [Dark Sea] Troubled Waters
BOX_CLOSEABLE = 36
EDEA = 2580061
BRIGHTON = 2580035
NEINHEART = 2580060
BOX_FLIP_CLOSEABLE = 56
GRENDEL_THE_REALLY_OLD = 2580062
EDEA_3007156 = 3007156
DOOR_TO_THE_DEPTHS = 993218062

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0#Fortunately, the Dark Sea isn't very far from Ereve. Even a small airship should be able to make the journey.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(BRIGHTON)
sm.sendSay("#face0#Is there any risk that we'll end up like the other airships that went missing in the Dark Sea?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendSay("#face0#I don't believe so. I used cloaking magic on my first visit, and never experienced any trouble with my airship. We'll do the same on this expedition, even though it means that we must limit the mission to a small team.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendSay("#face0#...Be cautious. You'll be far from rescue, and losing any of you would be a devastating blow to the Alliance.")
sm.sendSay("#face0#And #h0#, I'm sure you've already realized, but this may be the perfect opportunity to test the capabilities of the #bWorld Heart#k. If the situation calls for it, don't hold back.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Understood.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
sm.sendSay("#face0#...")
sm.setSpeakerType(4)
sm.setSpeakerID(EDEA_3007156)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
if not sm.sendAskYesNo("#face0#If you're prepared, you should be off.\r\n\r\n#b(*When you accept, you will move to the Dark Sea.)"):
    sm.dispose()
sm.warp(DOOR_TO_THE_DEPTHS)
sm.dispose()
