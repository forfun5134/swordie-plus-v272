# [Guild Castle] Blazing Brilliance (66654) - Grader asks if you think he'd destroy the castle; accepting plays the scene in his office
SCENE = 870001007
BOX_FLIP_CLOSEABLE = 56
BOX_CLOSEABLE = 36
BOX = 37
GRADER = 9401596

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setColor(1)
sm.sendNext("#fc0xFFbfbfbf#(An unfamiliar energy, different from that of the dragons, is radiating.)#k")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendSay("#face0#I wondered if that #bsmall fry#k survived, but only a small group returned.#k")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("...It's you. ")
sm.sendSay("The culprit who left the castle in this state.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendSay("#face0#Oh?#k")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Invading and destroying another's castle as you please... What is your intention?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendSay("#face0#Bwahaha... to invade and destroy as I please?")
sm.sendSay("#face1#Such petty judgment of an uncivilized race!")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Cut the nonsense and answer me, #fc0xFFff6600#Grader#k.\r\nI demand to know your intentions for capturing the castle.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendSay("#face0##fc0xFFff6600#Grader#k, you say. It's been a while since I've heard that name. Yes, that's what I was once called.")
sm.sendSay("#face0#However, names are #rmeaningless#k to dragons.\r\nThey were punished for their hubris of daring to give me a name.")
sm.setSpeakerType(4)
sm.setSpeakerID(GRADER)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
if sm.sendAskAccept2("#face1#Do you think I'd destroy the castle?\r\n\r\n#b*If you accept, you'll be moved."):
    sm.warp(SCENE)
sm.dispose()
