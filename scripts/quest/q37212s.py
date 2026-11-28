# Lethe story: [Lethe] Make Ready. Start
execfile("scripts/quest/_lethe_story.py")
QUEST_37212 = 37212

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(The safe is sealed.\r\nIt's time to find Haezel and sleep at last.)"):
    sm.dispose()
sm.startQuest(QUEST_37212)
