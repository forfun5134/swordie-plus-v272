# id 17525 ([Gollux] The Right Shoulder), field 863010000
HEART_TREE_GUARDIAN = 9390120
GOLLUX_COIN = 4310288
COIN_REWARD = 1

sm.setSpeakerID(HEART_TREE_GUARDIAN)
sm.sendNext("Are you done already?")
sm.sendSay("Good work on the right shoulder. You should be able to move to the next phase now.")
sm.sendSay("Here's a little something to celebrate your valor. Please go ahead.")
if not sm.canHold(GOLLUX_COIN, COIN_REWARD):
    sm.sendSayOkay("Please make room in your Etc inventory first.")
    sm.dispose()
sm.giveItem(GOLLUX_COIN, COIN_REWARD)
sm.completeQuestNoCheck(parentID)
sm.sendPrev("Check your inventory for the item.")
