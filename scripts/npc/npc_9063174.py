# Spiegelmann (Hyper Blink, Horizon Inside the Hat: the hat's forcedReturn, where a character that logged out inside the hat comes back)
SPIEGELMANN = 9063174
WORLD_INSIDE_THE_HAT = 102425
PARAM_4 = 4
ENTER = 1
LEAVE = 2

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
selection = sm.sendNext("Amazing, is it not? Welcome to the world inside the hat!\r\n\r\n#L1# Enter the #b#eWorld Inside the Hat#n#l\r\n#L2# Leave the hat#l")
if selection == ENTER and sm.hasQuestCompleted(WORLD_INSIDE_THE_HAT):
    sm.setParam(PARAM_4)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if sm.sendAskYesNo("Welcome! Take a good look inside the hat!\r\n\r\n#r* You will move to the another map if you accept.#k"):
        sm.hyperBlinkEnter()
else:
    sm.hyperBlinkLeave()
sm.dispose()
