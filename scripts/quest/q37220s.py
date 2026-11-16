# Lethe story: [Lethe] Slipping Through the Cracks. Start
execfile("scripts/quest/_lethe_story.py")
BRUCE_SCENE = 3007145
BRUCE = 1012111
QUEST_37220 = 37220

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
sm.sendNext("#face0#I don't know what you've heard, but we've been having all sorts of trouble since some wolves rampaged through the temple. We need to gather some rock fragments from the Golems in order to analyze them for magical corruption, but none of the explorers we've found could handle it.")
sm.setSpeakerType(4)
sm.setSpeakerID(BRUCE)
if not sm.sendAskYesNo("#face0#Please, defeat the golems in the temple and gather their stone fragments. I just need one from each type."):
    sm.dispose()
sm.startQuest(QUEST_37220)
sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.sendNext("#face0#Thank you. I'll leave it to you.")
