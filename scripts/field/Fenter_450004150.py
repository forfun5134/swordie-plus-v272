# Boss Lucid, phase 1 (Dreaming Forest): Normal 450004150, Hard 450004450, Easy 450004750.
# Hard spawns Hard Lucid (her own template and skills) with Hard's health
from net.swordie.ms.constants import BossConstants

NIGHTMARE_FLOWER = 8880166
NIGHTMARE_FLOWER_EASY = 8880158
LUCID_X = 1000
LUCID_Y = 43

flower = NIGHTMARE_FLOWER
if BossConstants.isLucidHardField(sm.getFieldID()):
    sm.spawnMob(BossConstants.LUCID_HARD_TEMPLATE_ID_1, LUCID_X, LUCID_Y, False, BossConstants.LUCID_HARD_HP_1)
elif BossConstants.isLucidEasyField(sm.getFieldID()):
    sm.spawnMob(BossConstants.LUCID_EASY_TEMPLATE_ID_1, LUCID_X, LUCID_Y, False, BossConstants.LUCID_EASY_HP_1)
    flower = NIGHTMARE_FLOWER_EASY
else:
    sm.spawnMob(BossConstants.LUCID_TEMPLATE_ID_1, LUCID_X, LUCID_Y, False, BossConstants.LUCID_HP_1)
sm.spawnMob(flower, LUCID_X, LUCID_Y, False, 1)
