# [Silent Crusade] A Cry for Help
# Jake's lines. The decline line is Quest.wz Say.img.
JAKE = 1052006
SUBWAY_TRANSTICKET = 2030028

sm.setSpeakerID(JAKE)
response = sm.sendAskYesNo("Somebody! Anybody! Help!")

if response:
    if not sm.canHold(SUBWAY_TRANSTICKET):
        sm.sendSayOkay("Please make some room in your 'use' inventory.")
        sm.dispose()

    sm.setParam(1)
    sm.sendNext("A lady followed a bunch of creeps into the Subway. They looked really dangerous. Can you head into the "
                "#bSubway Construction Site#k and make sure she's okay?")
    sm.sendSay("I'll send you to the Subway Ticketing Booth. Hurry!")
    chr.addItemToInventory(SUBWAY_TRANSTICKET, 1)
    sm.startQuest(parentID)
    sm.showQuestItemEffect(SUBWAY_TRANSTICKET, 1)
else:
    sm.sendSayOkay("What's wrong?")
