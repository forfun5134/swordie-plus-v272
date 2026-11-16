# 67309 [Sia Astelle] Finding the Next Constellation - start
STORY_LINE_CLOSEABLE = 36
ASTRONOMY_LAB_867172037 = 867172037
ISAAC = 9402180

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ISAAC)
sm.sendNext("#face10#Are you ready? Is it time to go to the lab?")
sm.warp(ASTRONOMY_LAB_867172037)
sm.dispose()
