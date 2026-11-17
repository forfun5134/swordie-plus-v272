# MAPLE Daily Gift Selection Box (2830001)
MAPLE_ADMINISTRATOR = 9010000
CHOICES = {1: (2534001, 1), 2: (2637168, 3)}

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
selection = sm.sendNext("Please select the item you'd like.\r\n\r\n#L1##b#i2534001:# #t2534001# x1#l\r\n#L2##b#i2637168:# #t2637168# x3#l")
if selection not in CHOICES:
    sm.dispose()
item, count = CHOICES[selection]
if sm.sendAskYesNo("Are you sure you want to receive #r#fs18##i%d:# #t%d:# x%d#fs12##k?" % (item, item, count)) and sm.canHold(item, count):
    sm.consumeItem()
    sm.giveItem(item, count)
    sm.sendSayOkay("\r\nI've given you #b#t%d:# x%d#k! \r\n\r\n\r\n#fUI/UIWindow2.img/QuestIcon/4/0##b#e\r\n#i%d:# #t%d:# x%d#n#k" % (item, count, item, item, count))
sm.dispose()
