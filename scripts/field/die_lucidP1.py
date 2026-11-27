# 8880140 / 8880141 (Lucid phase 1, Normal / Hard): the dream collapses (450004200 / 450004500, then phase 2).
# stays in the difficulty's own map set
from net.swordie.ms.constants import BossConstants
# only inside the Lucid instance maps; the same mob spawned in a test or GM map has no next map
if BossConstants.isLucidPhase1Field(sm.getFieldID()):
    sm.warpField(sm.getFieldID() + BossConstants.lucidStep(sm.getFieldID()), 0)
