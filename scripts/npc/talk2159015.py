# Cutie found in hide-and-seek (931000001). As GMS 272.3 shows it (packet capture resistance-opening, 2026-11-27): box
# chat, speaker type 3 with Cutie (2159013) as the inner speaker, param 0x24, color 1. Talking
# to her again isn't captured: that line is the old script's.
CUTIE = 2159013


def say(text, first):
    sm.setSpeakerType(3)
    sm.setParam(0x24)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(CUTIE)
    return sm.sendNext(text) if first else sm.sendSay(text)


if "exp3=1" not in sm.getQRValue(23007):
    say("#face0#Aw shucks. You're so good at this game!", True)
    say("#face0#Heehee. I'll come up with a good spot next time.", False)
    sm.giveExp(3)
    sm.addQRValue(23007, "exp3=1")
else:
    say('Hehehe... I should have hidden somewhere else.', True)
