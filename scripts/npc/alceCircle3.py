# 3rd Magic Pentagram
# 2111022
# Black Magician's Lab (261040000)
# Step 3 of activating the Black Mage's Pentacle for [Magatia's Secret] The Black Magician's Magic Pentagram.

pentagram = 3345
trust = 4031741
state = sm.getQRValue(pentagram) if sm.hasQuest(pentagram) else None

if state is not None and sm.hasItem(trust) and state == "2":
    chr.consumeItem(trust, 1)
    sm.setQRValue(pentagram, "3", False)
    sm.showNpcSpecialActionByTemplateId(parentID, "act33453")
    sm.chat("The third Magic Pentagram has reacted.")
    sm.showQuestItemEffect(trust, -1)
elif state in ("3", "4"):
    sm.sendNext("This Magic Pentagram is already in control.")
else:
    sm.chat("Nothing happens when you tried to activate the Magic Pentagram.")
