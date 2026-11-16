# 36541 [Dark Sea] Edea's Call
BOX_CLOSEABLE = 36
EDEA = 2580061
EDEA_3007156 = 3007156
OPERATIONS_CENTER = 993218060

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0##h0#, it's been some time since we last spoke. I've been told of the High Flora invasion in Ereve... Before anything else, I want to thank you for turning back the enemy advance. I know our victory was far from untarnished...but without you, I am certain it would have been far worse.")
sm.sendSay("#face0#The tragedy that befell Cygnus weighs heavily on all of us...yet, she wouldn't want us to lose hope. Now, more than ever, it is critical to show our enemies that our resolve remains strong.")
sm.sendSay("#face0#Which is why I'm contacting you, as fate would have it. I've discovered a way that the Alliance might be able to take back the momentum, which I would like to discuss with you.")
sm.sendSay("#face0#Would you be able to report to the Operations Center? I've just arrived myself, and given the sensitivity of this intelligence it would be best to discuss it in person.")
sm.setSpeakerType(4)
sm.setSpeakerID(EDEA_3007156)
if not sm.sendAskYesNo("#face0#If you have no other pressing concerns, I shall see you at the\nOperations Center. \r\n\r\n#b(*Accept to move to the Operations Center.)#k"):
    sm.dispose()
sm.warp(OPERATIONS_CENTER)
sm.dispose()
