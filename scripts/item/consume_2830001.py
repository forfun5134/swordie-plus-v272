# MAPLE Daily Gift Selection Box (2830001)
MAPLE_ADMINISTRATOR = 9010000
MEGA_BURNINATOR = 2534001

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
selection = sm.sendNext("Please select the item you'd like.\r\n\r\n#L1##b#i2534001:# #t2534001# x1#l\r\n#L2##b#i2637168:# #t2637168# x3#l")
if selection != 1:
    sm.dispose()
if sm.sendAskYesNo("Are you sure you want to receive #r#fs18##i2534001:# #t2534001:# x1#fs12##k?") and sm.canHold(MEGA_BURNINATOR):
    sm.consumeItem()
    sm.giveItem(MEGA_BURNINATOR)
    sm.sendSayOkay("\r\nI've given you #b#t2534001:# x1#k! \r\n\r\n\r\n#fUI/UIWindow2.img/QuestIcon/4/0##b#e\r\n#i2534001:# #t2534001:# x1#n#k")
sm.dispose()
