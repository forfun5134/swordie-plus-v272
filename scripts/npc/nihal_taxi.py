# Camel Cab 
# 2110005 (also 9000090, a hidden copy in Ariant)
# Warps between Ariant and Magatia through Outside North Entrance of Ariant and Sahel 1.

destinationDict = {
    260020000: {"MapID": 261000000}, # Outside North Entrance of Ariant => Magatia
    260020700: {"MapID": 260000000}, # Sahel 1 => Ariant
    260000000: {"MapID": 261000000}, # Ariant (NPC 9000090) => Magatia
}

CAMEL_CAB = 2110005
BOX_NPC = 4
SAHEL_FARE = 1500

destination = destinationDict.get(sm.getFieldID())
if destination is None:
    sm.sendSayOkay("The camels are resting. Come back later.")
elif sm.getFieldID() == 260020700:
    sm.setSpeakerType(3)
    sm.setParam(BOX_NPC)
    sm.setInnerOverrideSpeakerTemplateID(CAMEL_CAB)
    if sm.sendAskYesNo("Would you like to take the #b#p2110005##k to #b#m260000000##k, the Oasis town? The fare is #b1500 mesos#k."):
        if sm.getMesos() < SAHEL_FARE:
            sm.sendSayOkay("You don't have enough mesos.")
        else:
            sm.deductMesos(SAHEL_FARE)
            sm.warp(destination["MapID"])
else:
    response = sm.sendAskYesNo(sm.formatString("Would you like to go to #m{MapID}#?", destination))
    if response:
        sm.warp(destination["MapID"])
sm.dispose()
