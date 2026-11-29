# id 17534 ([Gollux] The Face of Fear), field 863000100
HEART_TREE_GUARDIAN = 9390120
GOLLUX_ENTRANCE_KEY = 4033981
KEY_EXPIRY_HOURS = 24

sm.setSpeakerID(HEART_TREE_GUARDIAN)
sm.sendNext("Now, I'll give you a chance to face Gollux in all its power.")
sm.sendSay("I can give you 1 Entrance Key per day.")
if not sm.sendAskYesNo("Would you like to receive your Entrance Key for today?"):
    sm.dispose()
elif not sm.giveItemWithExpiry(GOLLUX_ENTRANCE_KEY, KEY_EXPIRY_HOURS):
    sm.dispose()
else:
    sm.startQuest(parentID)
    sm.completeQuestNoCheck(parentID)
    sm.sendSayOkay("Check your inventory.")
