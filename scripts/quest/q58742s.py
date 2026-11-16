# 58742 [Mushroom Shrine Tales] Alms for the Dead - start
BORED_LOOKING_SPECTER = 9112007
PARAM_16 = 16
PARAM_4 = 4

sm.setSpeakerType(4)
sm.setSpeakerID(BORED_LOOKING_SPECTER)
sm.setParam(PARAM_16)
sm.sendNext("I should ask that creepy samurai skeleton about Nue.")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("If I could, I'd simply die of boredom.")
sm.setParam(PARAM_16)
sm.sendSay("Hey. So you're like a samurai or something?")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("Huh? Of course I am! I've been a samurai since I walked around on stubby meat-legs! Now what do you want?")
sm.setParam(PARAM_16)
sm.sendSay("Are you guarding this place?")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("Of course. I'm assisting #bLady Kubinashi#k.")
sm.setParam(PARAM_16)
sm.sendSay("You're don't seem like the other specters... Are you...")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendSay("Hmph! Enough questions! You're not even dead and you expect me to give you information for free?\r\n#b(The specter rubs his thumb and forefingers together in a universally understood gesture.)#k")
sm.startQuest(parentID)
sm.dispose()
