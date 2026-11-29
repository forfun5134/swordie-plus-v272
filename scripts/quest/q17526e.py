# id 17526 ([Gollux] The Left Shoulder), field 863010000
HEART_TREE_GUARDIAN = 9390120
GOLLUX_COIN = 4310288
COIN_REWARD = 2

sm.setSpeakerID(HEART_TREE_GUARDIAN)
sm.sendNext("Are you done already?")
sm.sendSay("The loss of its left arm should make this much easier. Perhaps the day we can restore Gollux to the peaceful creature it once was is nigh. You can move on to the next phase now.")
sm.sendSay("Here's a little something to celebrate your valor. Please go ahead.")
if not sm.canHold(GOLLUX_COIN, COIN_REWARD):
    sm.sendSayOkay("Please make room in your Etc inventory first.")
    sm.dispose()
sm.giveItem(GOLLUX_COIN, COIN_REWARD)
sm.completeQuestNoCheck(parentID)
sm.sendPrev("Check your inventory for the item.")
