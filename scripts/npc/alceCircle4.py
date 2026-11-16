# Center of the Magic Pentagram
# 2111023
# Black Magician's Lab (261040000)
# Final step to activate the Black Mage's Pentacle for [Magatia's Secret] The Black Magician's Magic Pentagram.

pentagram = 3345
state = sm.getQRValue(pentagram) if sm.hasQuest(pentagram) else None

if state == "3":
    sm.setQRValue(pentagram, "4", False)
    sm.playSound("Magatia/alceCircled", 100)
    sm.showNpcSpecialActionByTemplateId(parentID, "act33454")
    sm.chat("The Magic Pentagram is starting to light up.")
elif state == "4":
    sm.sendNext("The Magic Pentagram may have finally settled down.")
else:
    sm.chat("Nothing happens when you tried to activate the Magic Pentagram.")
