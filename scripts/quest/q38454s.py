# [Daily Quest] Chu Chu's Finest Cuisine
from net.swordie.ms.client.character.quest import DailyHuntQuest
import time

MASTER_LYCK = 3003152
reqMob = DailyHuntQuest.killCount(chr, parentID)

sm.setSpeakerID(MASTER_LYCK)
sm.sendNext("Help me cook a great dish to treat everyone to a feast.")
if sm.sendAskAccept("It would be great if you could help us, #h0#. Of course, we will give you rewards you'll find very useful."):
    if sm.sendAskAccept("Hello! I have a task for you today. Defeat " + str(reqMob) + " monsters around the #bChu Chu#k area."):
        if DailyHuntQuest.accept(chr, parentID) == 0:
            sm.sendSayOkay("This daily quest is unavailable right now.")
            sm.dispose()
        sm.setSpeakerID(MASTER_LYCK)
        sm.sendNext("Come see me after you finish the quest request. Don't forget to return #r#ebefore midnight#n#k!\r\nThe time is #r#e" + time.strftime("%Y/%m/%d %H:%M"))
    else:
        sm.setSpeakerID(MASTER_LYCK)
        sm.sendNext("Looks like you're not ready yet. Let me know when you are.")
else:
    sm.setSpeakerID(MASTER_LYCK)
    sm.sendNext("Looks like you're not ready yet. Let me know when you are.")
