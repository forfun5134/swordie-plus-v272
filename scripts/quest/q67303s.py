# 67303 [Sia Astelle] Traces of Sadalsuud - start
SIA_LINE_CLOSEABLE = 44
STORY_LINE_CLOSEABLE = 36
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#Where could the other constellations have fallen? We need to find any traces they left.")
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#It would be great if we could receive help from the Great Spirit again just like how we found Fomalhaut and Canopus...")
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face0#Do you remember? What that boy said earlier.\r\nHe heard something from an Information Dealer. Perhaps we could learn something that way?")
sm.startQuest(parentID)
sm.setSpeakerID(1002101)
sm.sendNext("I'm just a retired crewman. I'm focused on training powerful Explorers now.")
sm.dispose()
