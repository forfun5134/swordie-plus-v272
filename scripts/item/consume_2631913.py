# Special Medal of Honor
from net.swordie.ms.client.character import HyperBlink

SPECIAL_MEDAL_OF_HONOR = 2631913
HONOR_EXP = 10000

chr.addHonorExp(HONOR_EXP)
sm.consumeItem()
HyperBlink.onItemUsed(chr, SPECIAL_MEDAL_OF_HONOR)
