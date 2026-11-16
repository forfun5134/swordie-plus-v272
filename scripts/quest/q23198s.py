# [Black Wings] Purchasing a Disguise (23198): Stephan sells the Black Wings Hat for mesos or items
STEPHAN = 2153000
BLACK_WINGS_HAT = 1003134
PAY_MESOS = 0
DEMAND_MESOS = "M"
DEMAND_ITEMS = "I"

sm.setSpeakerID(STEPHAN)
sm.sendNext("As you can see by my uniform, I am a distinguished member of the Black Wings. If you were to purchase my hat, you might have a slim chance of slipping by our security measures.")
sm.sendSay("But of course, my hat doesn't come for free. If you're interested, I'll sell you this #t" + str(BLACK_WINGS_HAT) + "# for a...fair price.")
if sm.sendAskAccept2("How about it? Ready to make a deal?"):
    payment = sm.sendNext("Heh, I knew it. So, #bwhat can you offer in exchange for the hat#k? \r\n#b\r\n#L0# Mesos#l\r\n#L1# Items#l ")
    sm.setQuestEx(parentID, "demand", DEMAND_MESOS if payment == PAY_MESOS else DEMAND_ITEMS)
    sm.sendNext("Okay, talk to me again later. ")
    sm.startQuest(parentID)
sm.dispose()
