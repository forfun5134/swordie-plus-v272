if sm.hasQuest(23210):
    sm.warpInstanceIn(931050100)
elif sm.hasQuest(23211):
    sm.warp(931050110)
elif sm.hasQuest(23213):
    # Sparring with Mastema (23214) needs record 23206 to be exactly "1", and the client reads the quest record, not
    # only the ex one: set it (adding made it "1;1") and send both, as !qr does
    sm.createQuestWithQRValue(23206, "1", False)
    sm.updateQRValue(23206, True)
    sm.warp(931050110, 1)
elif sm.hasQuestCompleted(23213):
    sm.warp(931050110, 1)