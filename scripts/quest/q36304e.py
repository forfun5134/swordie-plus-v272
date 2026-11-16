# 36304 Sugar's Suggestion - end (Mai, Entrance to Adventurer Training Center)
STAGE_RECORD = 36300
SNAIL_SHELL = 4000019
COUNT = 10
BOAT_BOARDING_TICKET = 4033919
GIFT_BOX = 2431855
OVERRIDE_SPEAKER = 4

if not sm.hasItem(SNAIL_SHELL, COUNT):
    sm.dispose()
if not sm.canHold(BOAT_BOARDING_TICKET) or not sm.canHold(GIFT_BOX):
    sm.chatScript("Make room in your inventory first.")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(OVERRIDE_SPEAKER)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(12100)
sm.sendNext("Hi! Are you going on an adventure?")
sm.sendSay("Hmm, not just anyone can sail out and #bface the world#k,\r\nthough. Before I send you off with a ticket, you're going to have to show me you've got what it takes.")
sm.sendSay("All right, you brought all 10 Snail Shells! Here, this ticket will get you on board.")
sm.sendSay("Just give it to #bVasily#k at the dock, and you'll be on your way to Victoria Island.")
sm.sendSay("I wish you all the best of luck! And here, here's a little something to help you along.")
sm.giveItem(BOAT_BOARDING_TICKET)
sm.giveItem(GIFT_BOX)
sm.setQuestEx(STAGE_RECORD, "01", "h0")
sm.setQuestEx(STAGE_RECORD, "00", "h0")
sm.completeQuest(parentID)
sm.consumeItem(SNAIL_SHELL, COUNT)
sm.avatarOriented("UI/tutorial.img/202504UI/Inventory")
sm.dispose()
