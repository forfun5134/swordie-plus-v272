# 67329 [Sia Astelle] Strange Beings - end
STORY_LINE_CLOSEABLE = 36
OORT_CLOUD_867172029 = 867172029
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#Sia, we can catch our breath now.")
sm.sendSay("#face0#Sia, these creatures are multiplying faster than we can eliminate them. Look around. They're already covering this area again.")
sm.sendSay("#face0#This isn't good. We should return to Oort Cloud and examine the constellations.")
sm.completeQuest(parentID)
sm.warp(OORT_CLOUD_867172029)
sm.dispose()
