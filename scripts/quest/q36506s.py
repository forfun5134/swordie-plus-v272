# 36506 The Advanced Knight's Trial (Neinheart, start)
BOX_CLOSEABLE = 36
NEINHEART = 1541133
QUEST_ALERT = 1099
EREVE = 130000000

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#Hello, #h0#. It's been some time. I can see you've grown stronger. That's good for all of us.")
sm.sendSay("#face0#I've heard much about you. You've made quite a name for yourself, and not only among the Knights, but across the land.")
if sm.sendAskAccept2("#face0#Would you please come to Ereve? I have news about the future of the Knights, including you.\r\n\r\n#b(* When you accept, you will move to Ereve.)"):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.warp(EREVE)
sm.dispose()
