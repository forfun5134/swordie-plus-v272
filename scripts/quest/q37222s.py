# Lethe story: [Lethe] Community Service. Start
execfile("scripts/quest/_lethe_story.py")
BRUCE_LETTER = 4037500
BRUCE = 1012111
BRUCE_SCENE = 3007145
QUEST_37222 = 37222

sm.setSpeakerType(4)
sm.setSpeakerID(BRUCE)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
if not sm.sendAskYesNo("#face0#Here, this contains a full report on the situation in the temple--or really, the recent lack thereof. Please deliver it to #bAthena Pierce#k, with my compliments."):
    sm.dispose()
sm.startQuest(QUEST_37222)
if not sm.hasItem(BRUCE_LETTER):
    sm.giveItem(BRUCE_LETTER)
