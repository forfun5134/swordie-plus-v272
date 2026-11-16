# Black Mage's Lab
# 261040000
# User enter script
# Hints the magic symbols for [Magatia's Secret] The Black Mage's Pentacle.

pentacle = 3345

if sm.hasQuest(pentacle) and sm.getQRValue(pentacle) != "4":
    sm.lockInGameUI(True, True)
    sm.progressMessageFont(3, 30, 8, 0, "Click the magic symbol in the specified order to activate it.")
    sm.showEffect("Effect/Direction1.img/effect/aran1/tutorialClick/0", 3000, -110, -45, 0, 0, False, 0)
    sm.sendDelay(2000)
    sm.lockInGameUI(False, True)
