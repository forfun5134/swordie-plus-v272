# Subspace Crevasse : Zero's Temple (323090250)
BOX_FLIP = 41
MIRROR_WORLD_HENESYS = 323000000

if not sm.hasQuest(40923):
    sm.dispose()
sm.lockInGameUI(True, True)
sm.sendDelay(500)
sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(2400005)
sm.setParam(BOX_FLIP)
sm.sendNext("It's about time #p2430004# tells us where #p2430000# is.")
sm.setInnerOverrideSpeakerTemplateID(2400006)
sm.sendSay("I think he will soon")
sm.setInnerOverrideSpeakerTemplateID(2400005)
sm.sendSay("Don't you think it's weird that he seemed so worried about #p2430000#, even though HE was the one who locked him up?")
sm.setInnerOverrideSpeakerTemplateID(2400006)
sm.sendSay("Maybe he didn't actually want to lock  #p2430000# up...")
sm.setInnerOverrideSpeakerTemplateID(2400005)
sm.sendSay("It's so weird...")
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(MIRROR_WORLD_HENESYS)
sm.dispose()
