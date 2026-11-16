# 2nd Magic Pentagram
# 2111021
# Black Magician's Lab (261040000)
# Step 2 of activating the Black Mage's Pentacle for [Magatia's Secret] The Black Magician's Magic Pentagram.

pentagram = 3345
honesty = 4031740
state = sm.getQRValue(pentagram) if sm.hasQuest(pentagram) else None

if state is not None and sm.hasItem(honesty) and state == "1":
    chr.consumeItem(honesty, 1)
    sm.setQRValue(pentagram, "2", False)
    sm.showNpcSpecialActionByTemplateId(parentID, "act33452")
    sm.chat("The second Magic Pentagram has reacted.")
    sm.showQuestItemEffect(honesty, -1)
elif state in ("2", "3", "4"):
    sm.sendNext("This Magic Pentagram is already in control.")
else:
    sm.chat("Nothing happens when you tried to activate the Magic Pentagram.")
