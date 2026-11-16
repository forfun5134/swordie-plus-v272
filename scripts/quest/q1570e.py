# 1570 [Azwan] Alliance Mission
NEINHEART = 1101002
ALLIANCE_REPORT = 4161106
EXP = 129055

sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART)
sm.sendNext("The Black Mage has many followers. The most dangerous among them are the #rCommanders#k, whose actions have created ripples throughout Maple World. ")
sm.sendSay("The Demon, the Lion King, the Wing Master, the Pontifex, the Red Witch, the Tyrant, and Guwaru. Even though some have turned coat, they are still a formidable threat. And these are just the ones we know of--there may be new Commanders, as well.")
sm.sendSay("The Cygnus Knights are investigating not only the Black Mage, but his Commanders as well. We've managed to track a few of them down, but each Commander is powerful enough to stand against an entire army. We are not exactly prepared to fight them directly. ")
sm.sendSay("That's why we need people like you. Your mission is to gather intelligence, but should a Commander take a direct interest, only someone with your strength is powerful enough to survive such an encounter.")
sm.giveItem(ALLIANCE_REPORT)
sm.completeQuest(parentID)
sm.giveExp(EXP)
sm.sendSay("I've given you a document about the Commanders.")
sm.sendPrev("Your missions will only grow more challenging in the future. The Alliance is counting on your extraordinary abilities.")
sm.dispose()
