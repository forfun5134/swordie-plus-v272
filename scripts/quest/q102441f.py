# [Hyper Blink] Learn About Equipment Enhancement! (102441), the client's hand-in refused (Quest.wz failscript): its
# Check wants the necklace's ruc=0 (every upgrade slot used) and curStar=8, and scrolls don't report ruc, so the
# necklace is read now (HyperBlink.refreshEnhancement); once both hold, the mission's notice, and the hand-in works.
# GMS's own lines for a refused hand-in aren't captured: none here.
from net.swordie.ms.client.character import HyperBlink
if HyperBlink.refreshEnhancement(chr):
    sm.hyperBlinkNotice(parentID)
sm.dispose()
