# Altar of Desire, Verus Hilla's fight: Normal 450010930, Hard 450010500 (Map.wz onFirstUserEnter). The boss window's
# Hard entry marks its instance with HARD_MODE_KEY (boss-ui-entries.tsv).
from net.swordie.ms.constants import BossConstants

if sm.hasInstanceProperty(BossConstants.HARD_MODE_KEY):
    sm.spawnMob(BossConstants.VERUS_HILLA_HARD, 370, 266, BossConstants.VERUS_HILLA_HARD_HP)
else:
    sm.spawnMob(BossConstants.VERUS_HILLA, 370, 266, BossConstants.VERUS_HILLA_HP)
