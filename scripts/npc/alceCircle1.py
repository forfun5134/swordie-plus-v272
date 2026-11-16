# 1st Magic Pentagram
# 2111020
# Black Magician's Lab (261040000)
# Step 1 of activating the Black Mage's Pentacle for [Magatia's Secret] The Black Magician's Magic Pentagram.

pentagram = 3345
humility = 4031739
state = sm.getQRValue(pentagram) if sm.hasQuest(pentagram) else None

if state is not None and sm.hasItem(humility) and state == "":
    chr.consumeItem(humility, 1)
    sm.setQRValue(pentagram, "1", False)
    sm.showNpcSpecialActionByTemplateId(parentID, "act33451")
    sm.chat("The first Magic Pentagram has reacted.")
    sm.showQuestItemEffect(humility, -1)
elif state in ("1", "2", "3", "4"):
    sm.sendNext("This Magic Pentagram is already in control.")
else:
    sm.chat("Nothing happens when you tried to activate the Magic Pentagram.")
