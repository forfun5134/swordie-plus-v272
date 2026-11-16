# 38406 Overshadowed Paradise
PARAM_4 = 4
MASTER_TAI_YU = 3006163
QUEST_ALERT = 1099
HARSH_WINTER_2 = 410007036

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(MASTER_TAI_YU)
sm.sendNext("Oh, #h0#. Good to talk to you again.")
sm.sendSay("If you and Gaon have some time, could we discuss something?")
if sm.sendAskYesNo("I... have a favor to ask."):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.warp(HARSH_WINTER_2)
sm.dispose()
