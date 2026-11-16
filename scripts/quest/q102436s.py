# [Hyper Blink] Ready For the 3rd Job Advancement?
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
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Did you get used to your 2nd Job Advancement skills on the way to Lv. #b60#k?\r\nAt Lv. 60, you can receive your #b3rd Job Advancement#k!")
sm.setParam(BOX_FLIP)
sm.sendSay("I feel like I'm advancing through Jobs without a break!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#That's the beauty of the World Inside the Hat, isn't it? Hehe!")
sm.highlightUI(HAT_MENU, 0, 0, 122, 38)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You can always leave the hat by clicking the #bExit#k button at the top right, then open\r\nthe #bMaple Guide (F1)#k and proceed to the #bJob Advancement quest#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#After you finish your #b3rd Job Advancement#k, you can head to the\r\n#fEffect/BasicEff.img/MainNotice/Event/Default/0# #bEvent List#k and press #bHyper Blink#k to return here right away.")
sm.clearUIHighlights()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Wrap up your #b3rd Job Advancement#k and come back!\r\nDon't forget to use the #bMaple Guide#k for a fast return!")
if not sm.hyperBlinkAdvanced(parentID):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#I'll pop you into the outside world now!\r\nGood luck!")
    sm.hyperBlinkSendOut()
    if sm.getFieldID() == HENESYS:
        execfile("scripts/npc/hyperBlinkJobGuide.py")
sm.dispose()
