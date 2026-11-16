# [Hyper Blink] Welcome Inside My Hat!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Welcome to the world I've prepared!")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Where is this place?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Don't know where you are? We've entered my hat together!")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Inside a hat?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#That's right! It's called the World Inside the Hat! Hehehe...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#It's a world filled with all kinds of help for warriors who are new to Maple World!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#The new features I've prepared... you know, we can call them missions!\r\n\r\nIf you handle the missions well, you too will become a worthy warrior!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Would you like to try the missions I've prepared?")
if not answer:
    sm.dispose()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Good decision! Let's get started, then.\r\nFirst things first: as a matter of procedure, I must check to see if you #rhave a Job#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you haven't completed your 1st Job Advancement, go ahead and #rcomplete that first#k.")
sm.startQuest(parentID)
sm.dispose()
