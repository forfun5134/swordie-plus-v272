# Oarsman (Hejin Docks): the ship to Lith Harbor
execfile("scripts/quest/_moxuan_story.py")
OARSMAN = 9401359
HEJIN_BAY = 875001010
OARSMAN_BOX = 4


def oarsman(text, first=False):
    sm.setSpeakerType(3)
    sm.setParam(OARSMAN_BOX)
    sm.setColor(0)
    sm.setInnerOverrideSpeakerTemplateID(OARSMAN)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


oarsman("Ah, Hero. Word is that you're traveling far away to train. Thank you again for the peace you've brought us.", True)
oarsman("Everyone here will be praying for your success. Take care and come back to us safely.")
sm.setSpeakerType(3)
sm.setParam(OARSMAN_BOX)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(OARSMAN)
if sm.sendAskYesNo("This ship will arrive at Lith Harbor in Victoria Island 30 seconds after it sets sail. Would you like to climb aboard?"):
    sm.warp(HEJIN_BAY)
sm.dispose()
