# Lethe story: [Lethe] Hopeless Hounds. Start
execfile("scripts/quest/_lethe_story.py")
QUEST_37218 = 37218
BOWMAN_INSTRUCTIONAL_SCHOOL = 100000201

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(FEL)
if not sm.sendAskYesNo("#face0#We should head to the #bBowman Instructional School#k and see if the wolves held prisoner there are your vargr, Dominus!"):
    sm.dispose()
sm.startQuest(QUEST_37218)
sm.warp(BOWMAN_INSTRUCTIONAL_SCHOOL)
