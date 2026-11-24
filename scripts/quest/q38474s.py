# [Daily Quest] Moonbridge Research
from net.swordie.ms.client.character.quest import DailyHuntQuest
import time

VELIVAH = 3003810
reqMob = DailyHuntQuest.killCount(chr, parentID)

sm.setSpeakerID(VELIVAH)
sm.sendNext("There you are!")
sm.setPlayerAsSpeaker()
sm.sendSay("What's up, Velivah?")
sm.setSpeakerID(VELIVAH)
sm.sendSay("We have received a request from the Time Keeper. They want us to start #bresearching Moonbridge#k.")
sm.setPlayerAsSpeaker()
sm.sendSay("Research?")
sm.setSpeakerID(VELIVAH)
sm.sendSay("Yes! This research is #rmonster hunting#k to look into the changes in the area.")
if sm.sendAskAccept("It would be great if you could help us, #h0#. Of course, we will give you rewards you'll find very useful."):
    if sm.sendAskAccept("Hello! I have an investigation request today. Defeat " + str(reqMob) + " monsters around the #bMoonbridge#k area."):
        if DailyHuntQuest.accept(chr, parentID) == 0:
            sm.sendSayOkay("This daily quest is unavailable right now.")
            sm.dispose()
        sm.setSpeakerID(VELIVAH)
        sm.sendNext("Come see me after you finish the quest request. Don't forget to return #r#ebefore midnight#n#k!\r\nThe time is #r#e" + time.strftime("%Y/%m/%d %H:%M"))
    else:
        sm.setSpeakerID(VELIVAH)
        sm.sendNext("Looks like you're not ready yet. Let me know when you are.")
else:
    sm.setSpeakerID(VELIVAH)
    sm.sendNext("Looks like you're not ready yet. Let me know when you are.")
