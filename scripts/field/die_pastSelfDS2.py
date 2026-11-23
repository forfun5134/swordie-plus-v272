# 9001041
# Sparring with Mastema (23214) needs record 23206 to be exactly "1", and the client reads the quest record, not
# only the ex one: set it (adding made it "1;1") and send both, as !qr does
sm.createQuestWithQRValue(23206, "1", False)
sm.updateQRValue(23206, True)
sm.warpInstanceOut(310010000)