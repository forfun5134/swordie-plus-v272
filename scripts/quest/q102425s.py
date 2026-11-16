# [Hyper Blink] World Inside the Hat
SPIEGELMANN = 9063173
SPIEGELMANN_HAT = 9063175
HENESYS = 100000000
PARAM_2 = 2
PARAM_4 = 4
BOX = 37

def spiegelmann(text, first=False):
    sm.setParam(PARAM_4)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

def me(text):
    sm.setParam(PARAM_2)
    sm.sendSay(text)

def enter(text):
    sm.completeQuestNoCheck(parentID)
    sm.setParam(PARAM_4)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if sm.sendAskYesNo(text):
        sm.hyperBlinkEnter()
    sm.dispose()

sm.setSpeakerType(3)
if sm.getFieldID() == HENESYS and sm.getQuestEx(parentID, "dialog") == "1":
    spiegelmann("Oh! Couldn't pass up the hat, huh?\r\nHehehe...", True)
    enter("Take a closer look inside this hat!\r\n\r\n#r* You will move to the another map if you accept.#k")
sm.setQuestEx(parentID, {"start": "1", "npc": "0"})
spiegelmann("Oh, just in time! You're just the kind of adventuring sort I've been looking for!", True)
me("Which sort are you referring to?")
if sm.getFieldID() == HENESYS:
    spiegelmann("The sort who's familiar with the new features of this newfangled hat.")
    me("Does the hat have any special abilities?")
    spiegelmann("Of course! The world is full of powerful, mysterious hats. All hats are magical, really, in their own ways.")
    sm.setParam(PARAM_4)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if not sm.sendAskYesNo("Are you curious about the hat's new features?"):
        sm.dispose()
    enter("Take a closer look inside this hat!\r\n\r\n#r* You will move to another map if you accept.#k")
spiegelmann("The sort who's familiar with the new features of this new-fangled hat.")
me("Does the hat have any special abilities?")
spiegelmann("Of course! Hats of the world are all powerful and mysterious in their own ways.")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
if not sm.sendAskYesNo("Are you curious about the hat's new features?\r\n\r\nI'll bring you to where I am in Henesys right now!\r\n\r\n#r* If you accept, you will travel to Henesys.#k"):
    sm.dispose()
sm.systemMessage("Talk to Spiegelmann in Henesys.")
sm.setQuestEx(parentID, "dialog", "1")
sm.warp(HENESYS)
sm.setQuestEx(parentID, "start1", "1")
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN_HAT)
sm.sendNext("#face0#Talk to me! The hat's got some new surprises in store!\r\n\r\n#r* Talk to Spiegelmann to begin Hyper Blink.")
sm.dispose()
