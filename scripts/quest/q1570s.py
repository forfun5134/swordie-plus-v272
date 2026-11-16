# 1570 [Azwan] Alliance Mission
NEINHEART = 1101002
EREVE = 130000000

sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART)
if sm.sendAskAccept2("Welcome to the Alliance. Our mission is to combine our strength to defeat the Black Mage and protect Maple World. I've got a task for you. That's right, this is your first mission as an Alliance member. \r\n\r\n#b#e(If you accept, you will automatically move to Ereve.)#n#k"):
    sm.startQuest(parentID)
    sm.setParam(1)
    sm.sendNext("Perhaps this mission will seem premature, but this is all in the service of stopping the Black Mage. We've been preparing for this moment all along. The birth of the Alliance is only the beginning.")
    sm.warp(EREVE)
sm.dispose()
