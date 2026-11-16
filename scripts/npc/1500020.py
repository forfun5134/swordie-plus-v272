# Phiny the Fairy (1500020), Desolate Orchard 2: the rescued fairies thank you in [Ellinel Fairy Academy] The Second Escape (32126)
PARAM_5 = 5
PARAM_17 = 17
EPHONY_THE_FAIRY = 1500019
PHINY_THE_FAIRY = 1500020
KIDNAPPING_SITE = 101073201

if sm.hasQuest(32126):
    sm.setSpeakerType(3)
    sm.setParam(PARAM_5)
    sm.setInnerOverrideSpeakerTemplateID(EPHONY_THE_FAIRY)
    sm.sendNext("Whew! You saved me! I thought those monsters were gonna eat me up.")
    sm.setParam(PARAM_5)
    sm.setInnerOverrideSpeakerTemplateID(PHINY_THE_FAIRY)
    sm.sendSay("A-are you a h-hero?")
    sm.setParam(PARAM_17)
    sm.sendSay("#b(There were five missing in total... Where are the other kids?)#k")
    sm.setParam(PARAM_5)
    sm.setInnerOverrideSpeakerTemplateID(PHINY_THE_FAIRY)
    sm.sendSay("Ya gotta get Woonie and Tracy! I saw a shadow monster that was gonna eat them!")
    sm.setParam(PARAM_17)
    sm.sendSay("#bA shadow monster?#k")
    sm.warp(KIDNAPPING_SITE)
sm.dispose()
