from net.swordie.ms.constants import OzConstants

sm.lockDirection(True)
sm.blind(1, OzConstants.INTRO_BLIND_ALPHA, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.sayMonologue("#fs40#B - 14 F", False)
sm.sayMonologue("#fs20#Don't be fooled by the calm atmosphere of Floor 14. Mushroom Bats live here and let me tell you, those things are pretty strong.", False)
sm.sayMonologue("Use this shotgun to get rid of them.", False)
sm.sayMonologue("I'll wake them up, just get rid of them within 3 minutes.", False)
sm.sayMonologue("Also, be careful about your shots. If they miss the bats and damage the barrier, your time here will be reduced.", False)
sm.sayMonologue("It'll start right away, so on your mark, get set, go!", True)
sm.blind(0, 0, 0, OzConstants.INTRO_BLIND_MS)
sm.sendDelay(OzConstants.INTRO_DELAY_MS)
sm.lockDirection(False)

if chr.getInstance() is not None:
    chr.getInstance().warp(chr.getFieldID() + 1)
