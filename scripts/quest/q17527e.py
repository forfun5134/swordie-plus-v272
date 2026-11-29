# id 17527 ([Gollux] The Abdomen), field 863010000
HEART_TREE_GUARDIAN = 9390120
GOLLUX_COIN = 4310288
COIN_REWARD = 3

sm.setSpeakerID(HEART_TREE_GUARDIAN)
sm.sendNext("Are you done already?")
sm.sendSay("Well done. Now that you've neutralized the threat in Gollux's abdomen, only one fight remains. Let us talk strategy.")
sm.sendSay("I have prepared a gift to celebrate your strength.")
if not sm.canHold(GOLLUX_COIN, COIN_REWARD):
    sm.sendSayOkay("Please make room in your Etc inventory first.")
    sm.dispose()
sm.giveItem(GOLLUX_COIN, COIN_REWARD)
sm.completeQuestNoCheck(parentID)
sm.sendPrev("Check your inventory for the item.")
