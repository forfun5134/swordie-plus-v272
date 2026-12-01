from net.swordie.ms.constants import JobConstants

if sm.hasQuest(23211):
    sm.completeQuest(23211)

# Claudine receives Gabrielle's intel in the Secret Plaza.
resistance = JobConstants.isResistance(chr.getJob())
if sm.hasQuest(23191) and (resistance or sm.hasQuestCompleted(23192)):
    if sm.getQRValueByKey(23191, "resi") != "1":
        sm.setQRValue(23191, "resi", "1")
elif sm.hasQuestCompleted(23193) or (not resistance and sm.hasQuestCompleted(23191)):
    if sm.getQRValueByKey(23191, "quest") != "1":
        sm.setQRValue(23191, "quest", "1")
