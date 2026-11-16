# [Hyper Blink] Behold the 4th Job Advancement!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
HAT_MENU = 1147
HENESYS = 100000000

sm.setSpeakerType(3)
sm.setColor(1)
sm.startQuest(parentID)
sm.setQuestEx(parentID, "step", "1")
sm.setParam(BOX_FLIP)
sm.sendNext("Another Job Advancement...?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#This will be your last advancement within this realm!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Don't you think you'll feel complete after your 4th Job Advancement? It's like a fresh start!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Now it's time to complete your #b4th Job Advancement#k!\r\nYou should be quite familiar with the #bMaple Guide#k by now, right?")
sm.highlightUI(HAT_MENU, 0, 0, 122, 38)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You can always leave the hat by clicking the #bExit#k button at the top right, then open\r\nthe #bMaple Guide (F1)#k and proceed to the #bJob Advancement quest#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#After you finish your Job Advancement, head to the\r\n#fEffect/BasicEff.img/MainNotice/Event/Default/0# #bEvent List#k and press #bHyper Blink#k to return here!")
sm.clearUIHighlights()
if sm.hyperBlinkAdvanced(parentID):
    sm.hyperBlinkNotice(parentID)
else:
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#I'll pop you into the outside world now!\r\nGood luck!")
    sm.hyperBlinkSendOut()
    if sm.getFieldID() == HENESYS:
        execfile("scripts/npc/hyperBlinkJobGuide.py")
sm.dispose()
