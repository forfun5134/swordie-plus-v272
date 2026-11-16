# Grieving Grotto : Entrance to Grieving Grotto (800022000)
KAMAITACHI = 9111012
BOX_FLIP = 57
BOX = 37
AUDIENCE_CHAMBER = 800022001
ENTRYWAY = 800022300
THE_GRIEVING_GROTTO = 58739
KUBINASHI_S_SCHEMES = 58749
INFILTRATE_GRIEVING_GROTTO = 58750

if sm.hasQuest(THE_GRIEVING_GROTTO):
    sm.lockInGameUI(True, False)
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("There's a powerful darkness emanating from that cave.")
    sm.sendSay("Guess I'm going in!")
    sm.moveCameraBack(0)
    sm.lockInGameUI(False, True)
    sm.warp(AUDIENCE_CHAMBER)
elif sm.hasQuestCompleted(KUBINASHI_S_SCHEMES) and not sm.hasQuest(INFILTRATE_GRIEVING_GROTTO) and not sm.hasQuestCompleted(INFILTRATE_GRIEVING_GROTTO):
    sm.lockInGameUI(True, False)
    kamaitachi = sm.sendNpcController(KAMAITACHI, -260, -60)
    sm.showNpcSpecialActionByObjectId(kamaitachi, "summon", 0)
    sm.forcedFlip(True)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("Huh? Kamaitachi?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
    sm.sendSay("#face0#Hey, kiddo. You took so long that I came to check on you. \r\nWhat's the holdup?")
    sm.setParam(BOX_FLIP)
    sm.sendSay("I snooped around and gathered some evidence.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
    sm.sendSay("#face0#Neat. Learn anything interesting?")
    sm.setParam(BOX_FLIP)
    sm.sendSay("Yes! I think it's enough to expose the truth.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
    sm.sendSay("#face0#All right, kid, let's go!")
    sm.sendNpcController(kamaitachi, False)
    sm.lockInGameUI(False, True)
    sm.warp(ENTRYWAY)
sm.dispose()
