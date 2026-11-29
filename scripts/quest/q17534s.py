# id 17534 ([Gollux] The Face of Fear), field 863000100
HEART_TREE_GUARDIAN = 9390120
GOLLUX_ENTRANCE_KEY = 4033981
KEY_DAY_RECORD = 17535

sm.setSpeakerID(HEART_TREE_GUARDIAN)
sm.sendNext("Now, I'll give you a chance to face Gollux in all its power.")
sm.sendSay("I can give you up to 1 Entrance Keys per day.")
if not sm.sendAskYesNo("You now have 1 Entrance Key(s). Do you want all 1 Entrance Keys?"):
    sm.dispose()
if not sm.canHold(GOLLUX_ENTRANCE_KEY, 1):
    sm.sendSayOkay("Please make room in your Etc inventory first.")
    sm.dispose()
sm.giveItem(GOLLUX_ENTRANCE_KEY, 1)
if sm.getQRValue(KEY_DAY_RECORD):
    sm.setQRValue(KEY_DAY_RECORD, sm.getCurrentDateAsString(), False)
else:
    sm.startRecordQRValue(KEY_DAY_RECORD, sm.getCurrentDateAsString(), False)
sm.startQuest(parentID)
sm.completeQuestNoCheck(parentID)
sm.sendSayOkay("Check your inventory.")
