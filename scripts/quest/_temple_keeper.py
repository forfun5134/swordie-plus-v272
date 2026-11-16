# Temple of Time: Amnesiac Temple Keeper (2140007) talk helpers (execfile).
execfile("scripts/quest/_dialogue.py")

AMNESIAC_TEMPLE_KEEPER = 2140007


def _speak(param):
    npcSpeaker(AMNESIAC_TEMPLE_KEEPER, param)


def keeper(text):
    _speak(0)
    return sm.sendSay(text)


def you(text):
    _speak(PLAYER_SPEAKS)
    return sm.sendSay(text)


def askKeeper(text):
    _speak(0)
    return sm.sendAskAccept2(text)
