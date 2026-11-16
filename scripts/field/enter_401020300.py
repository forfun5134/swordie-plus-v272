# Forbidden Forest : Secret Merchant Meet-Up (401020300): Tonero answers the receiver of [Heliseum] Shadows of Grandis (38823)
execfile("scripts/quest/_dialogue.py")

TONERO = 3001004
SHADOWS_OF_GRANDIS = 38823
CANNON_QUEST = 38822


def tonero(text):
    npcSpeaker(TONERO, NPC_BOX)
    sm.sendSay(text)


def you(text):
    npcSpeaker(TONERO, PLAYER_SPEAKS)
    sm.sendSay(text)


if sm.hasQuest(SHADOWS_OF_GRANDIS) and not sm.isComplete(SHADOWS_OF_GRANDIS) and sm.getQRValue(CANNON_QUEST, "04") != "h1":
    tonero("This transmitter code is... Edea? You finally decided to trade with us!")
    you("#b(I say that I'm not Edea.)")
    tonero("What? You're not Edea? Then who are you? Why do you have the receiver I gave to the Nova's Supreme Commander?")
    you("#bEdea entrusted me with the trade.#k")
    tonero("Oh, Edea's too busy to deal with the likes of us, huh? I suppose you'll do instead... as long as I'm making profit.")
    tonero("But the interference is really bad. Hold on. #bThis'll be easier in person#k.")
    you("#b(The receiver goes silent.)#k")
    sm.setQRValue(CANNON_QUEST, "04", "h1")
sm.dispose()
