# id 22770 (Rook: Challenge Without Retreat), field 331001000
sm.setSpeakerType(3)
sm.setParam(4)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(1531001)
sm.sendNext("K? Kinesis? Hello-ooo? You still in there?")
sm.sendSay("THERE you are. I figured you wouldn't bite it that easily. Can't get a trace on you, though... where did you end up?")
sm.sendSay("I'm guessing you have quite a story. Yuna's waiting for you too, so hustle.")
sm.sendSay("I bet your power level rose since I saw you last. I can't WAIT to chart you.")
if sm.sendAskYesNo("You wanna go ahead and update your data? Say yes.\r\n\r\n#b(Accept for 2nd Job Advancement.)#k\r\n\r\n#b#i1142864# #t1142864#\r\n#b#i1353201# #t1353201#"):
    if sm.canHold(1142864) and sm.canHold(1353201):
        sm.giveItem(1353201)
        sm.giveItem(1142864)
        sm.jobAdvance(14210)
        sm.startQuest(parentID)
        sm.completeQuestNoRewards(parentID)
        sm.giveExp(8000)
        sm.sendNext("Boom. Upgrade complete. Why not try out the goods?")
    else:
        sm.sendNext("Please have 2 or more free spaces in your EQUIP Inventory.")
