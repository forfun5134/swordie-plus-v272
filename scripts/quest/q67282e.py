# 67282 [Sia Astelle] Finding Something Rare - end
SIA_LINE_CLOSEABLE = 44
LITH_HARBOR_867172065 = 867172065
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#This should be enough. Let's go back.")
sm.completeQuest(parentID)
sm.warp(LITH_HARBOR_867172065)
sm.dispose()
