# 36330 Signs of Suspicion - Athena Pierce calls the player to the Bowman Instructional School, where the story
# scene plays (field/enter_993166010.py)
BOX_CLOSEABLE = 36
ATHENA_PIERCE = 1541027
QUEST_ALERT = 1099
BOWMAN_INSTRUCTIONAL_SCHOOL = 993166010

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ATHENA_PIERCE)
if sm.sendAskAccept2("#face0#Long time no see, #h0#. Once again, I have a favor to ask you. Can you come to the Bowman Instructional School, please? Right away, if you can."):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.warp(BOWMAN_INSTRUCTIONAL_SCHOOL)
sm.dispose()
