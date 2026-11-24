# [Daily Quest] Odium Area Expedition
from net.swordie.ms.client.character.quest import DailyHuntQuest
import time

SYASYA = 3005532
reqMob = DailyHuntQuest.killCount(chr, parentID)

sm.setSpeakerID(SYASYA)
if sm.sendAskAccept("I have a task for you today. Defeat " + str(reqMob) + " monsters around #bOdium#k. Will you help?"):
    if DailyHuntQuest.accept(chr, parentID) == 0:
        sm.sendSayOkay("This daily quest is unavailable right now.")
        sm.dispose()
    sm.sendNext("Come see me when you're done. Don't forget to return #r#ebefore midnight#n#k!")
else:
    sm.sendNext("Let me know when you're ready.")
