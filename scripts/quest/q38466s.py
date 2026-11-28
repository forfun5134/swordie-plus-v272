# [Daily Quest] Save the Morass
from net.swordie.ms.client.character.quest import DailyHuntQuest
import time

JEAN = 3003432
reqMob = DailyHuntQuest.killCount(chr, parentID)

sm.setSpeakerID(JEAN)
sm.sendNext("Oh #h0#, I have been looking for you, I have something that needs your help...")
sm.setPlayerAsSpeaker()
sm.sendSay("What is it, Jean?")
sm.setSpeakerID(JEAN)
sm.sendSay("Please help us protect the #bMorass#k so that it does not become just a memory.")
if sm.sendAskAccept("It would be great if you could help us, #h0#. Of course, we will give you rewards you'll find very useful."):
    if sm.sendAskAccept("Hello! I need you to defeat " + str(reqMob) + " monsters around the #bMorass#k area."):
        if DailyHuntQuest.accept(chr, parentID) == 0:
            sm.sendSayOkay("This daily quest is unavailable right now.")
            sm.dispose()
        sm.setSpeakerID(JEAN)
        sm.sendNext("Come see me after you finish the quest request. Don't forget to return #r#ebefore midnight#n#k!\r\nThe time is #r#e" + time.strftime("%Y/%m/%d %H:%M"))
    else:
        sm.setSpeakerID(JEAN)
        sm.sendNext("Looks like you're not ready yet. Let me know when you are.")
else:
    sm.setSpeakerID(JEAN)
    sm.sendNext("Looks like you're not ready yet. Let me know when you are.")
