# Picture Frame
# 2111013
# Home of the Missing Alchemist (261000001)
# Produces a Silver Pendant for [Magatia's Secret] Phyllia's Pendant.

silverPendant = 4031697
phylliaPendant = 3322

if sm.hasQuest(phylliaPendant):
    if sm.canHold(silverPendant) and not sm.hasItem(silverPendant):
        chr.addItemToInventory(silverPendant, 1)
        sm.showQuestItemEffect(silverPendant, 1)
        sm.sendSayOkay("You unhook the clasp holding the back of the frame closed, revealing a secret space within. "
        "Inside, you find a silver pendant. You removing the pendant carefully, then close the frame and put it back on the table.")
    elif sm.hasItem(silverPendant):
        sm.sendSayOkay("There's nothing behind the frame anymore.")
    else:
        sm.sendNext("Unable to take what's inside the frame because your Etc. inventory is full.")
else:
    sm.sendSayOkay("A picture frame of a gentlemanly alchemist. Is he the missing alchemist?")