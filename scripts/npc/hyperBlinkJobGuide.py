HENESYS = 100000000
MAPLE_GUIDE = 1332
SPIEGELMANN = 9063175
BOX = 37

sm.setQuestEx(parentID, "guide", "1")
sm.closeUI(MAPLE_GUIDE)
sm.openUI(MAPLE_GUIDE)
sm.moveUI(MAPLE_GUIDE, 950, 170)
sm.highlightUI(MAPLE_GUIDE, 0, 0, 135, 105)
try:
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendNext("#face0#Good, good, you made it.\r\nNow open the #bMaple Guide#k and click the #bJob Advancement Quest#k button!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#After your #bJob Advancement#k, come look for me, #bSpiegelmann#k, in #bHenesys#k,\r\nor return to the World Inside the Hat by clicking #bHyper Blink#k in the #fEffect/BasicEff.img/MainNotice/Event/Default/0# #bEvent List#k!")
finally:
    if sm.getFieldID() == HENESYS:
        sm.clearUIHighlights()
