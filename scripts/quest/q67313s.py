# 67313 [Sia Astelle] Source of the Singularity - start
STORY_LINE_CLOSEABLE = 36
MEMORY_KEEPERS_ROOM = 867172049
ISAAC = 9402180

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ISAAC)
sm.sendNext("#face0#The Memory Keeper's eyes may be covered, but he can see things we'd never be able to observe with a telescope.")
sm.sendSay("#face9#You'd be surprised by how much the Memory Keeper can see, even with his covered eyes.")
sm.warp(MEMORY_KEEPERS_ROOM)
sm.dispose()
