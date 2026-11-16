# Arthur's Equipment Rental (Event List, Challenger World group): the intro the first time, then the rental window
from net.swordie.ms.client.character.items import ItemRental

if sm.hasQuestCompleted(ItemRental.INTRO_RECORD):
    ItemRental.open(chr)
else:
    sm.setSpeakerType(3)
    sm.setParam(0)
    if sm.sendAskAccept2("Would you like to learn more about the equipment rental?"):
        ItemRental.startIntro(chr)
        sm.warp(ItemRental.INTRO_FIELD)
