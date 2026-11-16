# Specter Captain (9112021): the chase after Caught Red-handed
SPECTER_CAPTAIN = 9112021
SPECTER_CAPTAIN_9111025 = 9111025
CAUGHT_RED_HANDED = 58751
THE_ESCAPE = 800022430
PARAM_4 = 4

if sm.hasQuestCompleted(CAUGHT_RED_HANDED):
    sm.dispose()
if not sm.hasQuest(CAUGHT_RED_HANDED):
    sm.startQuest(CAUGHT_RED_HANDED)
sm.setQuestEx(CAUGHT_RED_HANDED, "tryCount", "0")
sm.setSpeakerType(4)
sm.setSpeakerID(SPECTER_CAPTAIN)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPECTER_CAPTAIN_9111025)
if sm.sendAskYesNo("It's over for you two!\r\n(The chase will begin when you accept.)"):
    sm.setQuestEx(CAUGHT_RED_HANDED, "tryCount", "1")
    sm.warpInstanceIn(THE_ESCAPE, 0)
sm.dispose()
