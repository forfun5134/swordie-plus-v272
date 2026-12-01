from net.swordie.ms.enums import Stat

PORRIDGE = 2270041

if not sm.canHold(PORRIDGE, 10):
    sm.chat("Make room in your Use inventory.")
elif sm.questEndDialogue(parentID):
    sm.consumeItem(4034641, 10)
    sm.consumeItem(4034642, 10)
    sm.giveItem(PORRIDGE, 10)
    sm.giveExp(511795)
    chr.addTraitExp(Stat.craftEXP, 10)
