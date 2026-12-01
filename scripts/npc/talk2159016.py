# Von found in hide-and-seek (931000001). As GMS 272.3 shows it (packet capture resistance-opening, 2026-11-27): box
# chat, speaker type 3 with Von (2159014) as the inner speaker, param 0x24, color 1. Talking
# to him again: his last line.
VON = 2159014


def say(text, first):
    sm.setSpeakerType(3)
    sm.setParam(0x24)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(VON)
    return sm.sendNext(text) if first else sm.sendSay(text)


if "exp4=1" not in sm.getQRValue(23007):
    say("#face0#D'oh! You found me. But I'm tiny! Are you a hide-and-seek genius or something?", True)
    say("#face0#Oh, well. I think I've earned a treat for lasting this long.", False)
    sm.giveExp(3)
    sm.addQRValue(23007, "exp4=1")
else:
    say("#face0#Oh, well. I think I've earned a treat for lasting this long.", True)
