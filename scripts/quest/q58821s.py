# 58821 [Mushroom Shrine Tales] On the Wings of Fate - start
BOX = 37
TENGU = 9111008
BOX_FLIP_CLOSEABLE = 56

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
sm.sendNext("#face0#There's something I must explain about the Wings of Fate. ")
sm.setParam(BOX_FLIP_CLOSEABLE)
selection = sm.sendNext("\r\n#L0#Listen to an explanation on the Wings of Fate. #l\r\n#L1# I already know about it. #l")
if selection != 0:
    sm.dispose()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
sm.sendNext("#face0#The Wings of Fate are special wings that grow in strength with the ties binding the people of Zipangu to one another. ")
sm.sendSay("#face0#You can call on your relationships with others to grant a special power to the wings. ")
sm.sendSay("#face0#Equip the wings and open the Threads of fate.")
sm.sendSay("#face0#Harness the powers of friendship, and fight for peace in Zipangu. ")
sm.sendSay("#face0#If you lose the Wings of Fate, speak to me again.")
sm.completeQuestNoCheck(parentID)
sm.dispose()
