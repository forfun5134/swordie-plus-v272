# Ulrika found in hide-and-seek (931000001). As GMS 272.3 shows it (packet capture resistance-opening, 2026-11-27): box
# chat, speaker type 3 with Ulrika (2159001) as the inner speaker, param 0x24, color 1. Talking
# to her again: her last line (as Jun and Von do in the capture).
ULRIKA = 2159001


def say(text, first):
    sm.setSpeakerType(3)
    sm.setParam(0x24)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(ULRIKA)
    return sm.sendNext(text) if first else sm.sendSay(text)


if "exp2=1" not in sm.getQRValue(23007):
    say("#face0#What? How'd you find me up here? Ugh...", True)
    say("#face0#Have you found Jun and Von yet? Von's tricky so keep your eyes open.", False)
    sm.giveExp(5)
    sm.addQRValue(23007, "exp2=1")
else:
    say("#face0#Have you found Jun and Von yet? Von's tricky so keep your eyes open.", True)
