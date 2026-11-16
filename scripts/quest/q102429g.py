# [Hyper Blink] Potions Are Essential!
GUIDE_UI = 1561
MISSION_UI = 1562
INVENTORY = 0

sm.closeUI(GUIDE_UI)
sm.closeUI(MISSION_UI)
sm.setQuestEx(parentID, "step", "done")
sm.closeUI(INVENTORY)
sm.closeUI(MISSION_UI)
sm.openUI(GUIDE_UI)
sm.hyperBlinkNotice(parentID)
sm.dispose()
