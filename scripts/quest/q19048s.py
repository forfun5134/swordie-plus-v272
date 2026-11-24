# [Daily Quest] Cleaning Up Kronos
from net.swordie.ms.client.character.quest import DailyHuntQuest
NEINHEART = 3007108
reqMob = DailyHuntQuest.killCount(chr, parentID)

sm.setSpeakerID(NEINHEART)
if sm.sendAskAccept("I have a task for you today. Defeat " + str(reqMob) + " monsters around #bGeardock#k. Will you help?"):
    if DailyHuntQuest.accept(chr, parentID) == 0:
        sm.sendSayOkay("This daily quest is unavailable right now.")
        sm.dispose()
    sm.sendNext("Come see me when you're done. Don't forget to return #r#ebefore midnight#n#k!")
else:
    sm.sendNext("Let me know when you're ready.")
