# [Hyper Blink] Use the New Power!
GUIDE_UI = 1561
MISSION_UI = 1562
SKILLS = 3

for ui in (GUIDE_UI, MISSION_UI, MISSION_UI):
    sm.closeUI(ui)
sm.setQuestEx(parentID, "step", "done")
sm.clearUIHighlights()
sm.closeUI(SKILLS)
sm.openUI(GUIDE_UI)
sm.closeUI(MISSION_UI)
sm.hyperBlinkNotice(parentID)
sm.dispose()
