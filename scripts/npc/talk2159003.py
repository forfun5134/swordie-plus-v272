# Jun found in hide-and-seek (931000001). As GMS 272.3 shows it (packet capture resistance-opening, 2026-11-27): box
# chat, speaker type 3 with Jun (2159000) as the inner speaker, param 0x24, color 1. Talking
# to him again: his last line.
JUN = 2159000


def say(text, first):
    sm.setSpeakerType(3)
    sm.setParam(0x24)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(JUN)
    return sm.sendNext(text) if first else sm.sendSay(text)


if "exp1=1" not in sm.getQRValue(23007):
    say('#face0#Eep! Aw, man.', True)
    say('#face0#If only this cart had been a little bigger...', False)
    say("#face0#Have you found Ulrika and Von yet? Ulrika thinks she's good at this game, but Von's the real pro.", False)
    sm.giveExp(5)
    sm.addQRValue(23007, "exp1=1")
else:
    say("#face0#Have you found Ulrika and Von yet? Ulrika thinks she's good at this game, but Von's the real pro.", True)
