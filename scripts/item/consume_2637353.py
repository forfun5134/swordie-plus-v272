# EXP Voucher: EXP scaled to the character's level (Lv. 200-260; Lv. 260+ uses Lv. 260).
from net.swordie.ms.constants import GameConstants, JobConstants, QuestConstants

MIN_LEVEL = 200
MAX_SCALED_LEVEL = 260
EXP_BY_LEVEL = [  # Lv. 200 to 260
    7404000, 7605000, 7808000, 8035000, 8242000, 8450000, 8661000, 8895000, 9109000, 9325000,
    18601000, 19026000, 19504000, 19936000, 20372000, 20861000, 21340000, 21801000, 22249000, 22755000,
    23211000, 23724000, 24186000, 24707000, 25176000, 25704000, 26238000, 26717000, 27258000, 27802000,
    29503000, 30080000, 30660000, 31178000, 31766000, 32360000, 32959000, 33488000, 34093000, 34701000,
    35312000, 36422000, 37051000, 37610000, 38248000, 38889000, 39533000, 40182000, 40835000, 41492000,
    43861000, 44553000, 45249000, 45949000, 46654000, 47360000, 48073000, 48788000, 49595000, 50321000,
    76572000,
]

if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be used by characters #b#eLv. 200#n#k or above." % parentID)
elif JobConstants.isZero(chr.getJob()) and not chr.getQuestManager().hasQuestCompleted(QuestConstants.ZERO_LAST_QUEST):
    sm.sendSayOkay("Zero characters can only use #t%d:# after completing #b#eStory Quest Act 2#n#k." % parentID)
elif chr.getLevel() >= GameConstants.MAX_CHAR_LEVEL:
    sm.sendSayOkay("Maximum-level characters cannot benefit from this item.")
else:
    exp_per_voucher = EXP_BY_LEVEL[min(chr.getLevel(), MAX_SCALED_LEVEL) - MIN_LEVEL]
    owned = sm.getQuantityOfItem(parentID)
    count = 1
    if owned > 1:
        count = sm.sendAskNumber(
            "How many #t%d:# would you like to use?\r\n(Each grants #b%s#k EXP; you have #r%d#k.)"
            % (parentID, "{:,}".format(exp_per_voucher), owned),
            1, 1, owned,
        )
    if count > 0 and sm.getQuantityOfItem(parentID) >= count:
        total_exp = exp_per_voucher * count
        sm.consumeItem(parentID, count)
        chr.addExp(total_exp)
        sm.sendSayOkay("You gained #b#e" + "{:,}".format(total_exp) + "#k#n EXP.")
