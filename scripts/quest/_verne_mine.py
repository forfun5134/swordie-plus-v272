# Verne Mine story (Edelstein, quests 20991-20996 and 23179-23194): shared by its quest scripts (execfile).

execfile("scripts/quest/_dialogue.py")

EDELSTEIN = 310000000
FERDI = 2580032
ULRIKA = 2580042
JUN = 2580043
VON = 2580044
BAVAN = 2159489
ALBERT = 2159502
GABRIELLE = 2159503
WONNY = 2159589
BUCK_TEETH = 2159504
KWAN = 2159505
CLAUDINE = 2580033
J = 2159009
SHAFT_1 = 310050500
ALBERTS_BOX = 4037280
GABRIELLES_CLOTHES = 4037284
GABRIELLES_LETTER = 4037285
BLACK_WINGS_HAT = 1003134
HAT_REFUND = 100000


def speak(who, param):
    sm.setSpeakerType(3)
    sm.setParam(param)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(who)


def line(who, text, first=False, param=BOX_CLOSEABLE):
    speak(who, param)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def ask(who, text, param=BOX_CLOSEABLE):
    speak(who, param)
    return sm.sendAskAccept2(text)
