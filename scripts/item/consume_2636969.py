# Heliseum Communicator (2636969): [Heliseum] Shadows of Grandis (38823) calls Tonero from the Secret Merchant Meet-Up
execfile("scripts/quest/_dialogue.py")

TONERO = 3001004
SHADOWS_OF_GRANDIS = 38823
CANNON_QUEST = 38822
CALL_KEY = "04"
CALL_ANSWERED = "h1"


def tonero(text, first=False):
    sm.setSpeakerType(SPEAKER_NPC)
    sm.setSpeakerID(TONERO)
    sm.setParam(NPC_BOX)
    sm.setInnerOverrideSpeakerTemplateID(TONERO)
    return sm.sendNext(text) if first else sm.sendSay(text)


def you(text):
    sm.setParam(PLAYER_SPEAKS)
    sm.setInnerOverrideSpeakerTemplateID(0)
    return sm.sendSay(text)


if sm.hasQuest(SHADOWS_OF_GRANDIS):
    tonero("This transmitter code is... Edea? You finally decided to trade with us!", True)
    you("#b(I say that I'm not Edea.)")
    tonero("What? You're not Edea? Then who are you? Why do you have the receiver I gave to the Nova's Supreme Commander?")
    you("#bEdea entrusted me with the trade.#k")
    tonero("Oh, Edea's too busy to deal with the likes of us, huh? I suppose you'll do instead... as long as I'm making profit.")
    tonero("But the interference is really bad. Hold on. #bThis'll be easier in person#k.")
    you("#b(The receiver goes silent.)#k")
    sm.setQRValue(CANNON_QUEST, CALL_KEY, CALL_ANSWERED)
sm.dispose()
