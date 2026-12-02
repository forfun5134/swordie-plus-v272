from net.swordie.ms.enums import Stat

# Huang Zhen needs these ingredients for the next quest.
if sm.questEndDialogue(parentID):
    sm.giveExp(511795)
    chr.addTraitExp(Stat.craftEXP, 10)
