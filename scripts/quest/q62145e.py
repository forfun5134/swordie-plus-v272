from net.swordie.ms.enums import Stat

# Check.wz requires 50 of each ingredient and 500,000 mesos. Act.wz leaves the exchange to the script.
if sm.getMesos() >= 500000 and sm.questEndDialogue(parentID):
    sm.consumeItem(4009373, 50)
    sm.consumeItem(4009360, 50)
    sm.deductMesos(500000)
    sm.giveExp(2047181)
    chr.addTraitExp(Stat.craftEXP, 10)
