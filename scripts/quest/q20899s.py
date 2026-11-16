# 20899 Cygnus Constellation
BOX_CLOSEABLE = 36
CYGNUS = 1541131
BOX = 37
QUEST_ALERT = 1099
EREVE = 130000000

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.sendNext("#face0#Hello, #h0#. It's wonderful to see how much you've grown. Do you have a moment? I have something to tell you.")
sm.sendSay("#face0#Shinsoo has taken her leave of this place for now.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
if sm.sendAskAccept2("#face0#She has told me of your exploits and of how strong you have become, #b#h0##k. I would like to give you a special Medal. Come find me in Ereve.\r\n\r\n#b(* When you accept, you will move to Ereve.)"):
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.warp(EREVE)
sm.dispose()
