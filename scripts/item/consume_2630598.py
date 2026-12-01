# Cozy Mushroom House Blueprint: adds Cozy Mushroom House Plans A-C (Construction templates 2-4, Etc/myHome.img) to the
# [Home] Build list and is used up, with GMS's message (GMS 272.3 packet capture 2026-11-21, recording-04).
if sm.unlockHomeTemplates(2, 3, 4) > 0:
    sm.consumeItem(2630598)
    sm.systemMessage("The Cozy Mushroom House blueprint has been added!")
else:
    sm.chat("You already own that building customization.")
sm.dispose()
