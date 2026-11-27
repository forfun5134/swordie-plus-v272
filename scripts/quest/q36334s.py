# 36334 Echoes of the Mysterious Voice - at level 200 the voice speaks one last time on the Explorer Job
# Advancement Map (field/enter_993166033.py), which completes the quest and brings the player back here
SELF_CLOSEABLE = 548
PLAYER = sm.getExplorerStorySpeaker()
QUEST_ALERT = 1099
EXPLORER_JOB_ADVANCEMENT_MAP = 993166033

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0##fc0xFFbfbfbf#(I hear something in my head...)")
if sm.sendAskAccept2("#face0##fc0xFFbfbfbf#(Gotta concentrate on the voice.)"):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.setQRValue(parentID, "rMap", str(sm.getFieldID()))
    sm.warp(EXPLORER_JOB_ADVANCEMENT_MAP)
sm.dispose()
