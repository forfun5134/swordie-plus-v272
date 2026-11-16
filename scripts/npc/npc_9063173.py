# Spiegelmann (Hyper Blink, Henesys)
SPIEGELMANN = 9063173
WORLD_INSIDE_THE_HAT = 102425
PARAM_4 = 4
ENTER = 1

sm.setSpeakerType(3)
while True:
    sm.setParam(PARAM_4)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    selection = sm.sendNext("What can I do for you?\r\n\r\n#L1# Enter the #b#eWorld Inside the Hat#n#l\r\n#L2# Tell me about #b#eHyper Blink#n.#l\r\n#L3# Talk to Spiegelmann#l\r\n\r\n#L99##kI don't have any questions.#l")
    if selection != ENTER or not sm.hasQuestCompleted(WORLD_INSIDE_THE_HAT):
        break
    sm.setParam(PARAM_4)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if sm.sendAskYesNo("Welcome! Take a good look inside the hat!\r\n\r\n#r* You will move to the another map if you accept.#k"):
        sm.hyperBlinkEnter()
        break
sm.dispose()
