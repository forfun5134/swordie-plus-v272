# Advanced EXP Voucher: EXP scaled to the character's level.
# GMS requires Lv. 260+; String.wz says Lv. 290+ gets the Lv. 290 amount. The client data has no amounts.
# Amounts follow ceil(base EXP of the same-level Grandis mob in Mob.wz (8645xxx) * 225 / 1000) * 1000,
# checked against Mob.wz at Lv. 260, 270, 280 and 290. Lv. 265 uses the wiki's 462,779,000 (the formula
# gives 462,820,000).
from net.swordie.ms.constants import GameConstants, JobConstants, QuestConstants

MIN_LEVEL = 260
EXP_BY_LEVEL = [  # Lv. 260 to 290
    388229000, 393816000, 399411000, 405046000, 411393000,
    462779000, 469175000, 475554000, 482760000, 489212000,
    550174000, 558301000, 565568000, 572884000, 581154000,
    653181000, 661414000, 670728000, 679048000, 688437000,
    773107000, 783656000, 793073000, 803703000, 813213000,
    914168000, 924819000, 936844000, 948944000, 959736000,
    1078497000,
]

if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be used by characters #b#eLv. 260#n#k or above." % parentID)
elif JobConstants.isZero(chr.getJob()) and not chr.getQuestManager().hasQuestCompleted(QuestConstants.ZERO_LAST_QUEST):
    # String.wz: "In the case of Zero, only Lv. 260+ characters who have completed Story Quest Act 2 can use this."
    # (40914 ends Act 2.) The refusal is not known on GMS; this wording is inferred.
    sm.sendSayOkay("Zero characters can only use #t%d:# after completing #b#eStory Quest Act 2#n#k." % parentID)
elif chr.getLevel() >= GameConstants.MAX_CHAR_LEVEL:
    sm.sendSayOkay("Maximum-level characters cannot benefit from this item.")
else:
    EXP_PER_VOUCHER = EXP_BY_LEVEL[min(chr.getLevel(), 290) - MIN_LEVEL]
    sm.consumeItem()
    chr.addExp(EXP_PER_VOUCHER)
    sm.sendSayOkay("You gained #b#e" + "{:,}".format(EXP_PER_VOUCHER) + "#k#n EXP.")
