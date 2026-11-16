# 32161 [Riena Strait] Strait Talk Express - start
LILIN = 1201000

sm.setSpeakerID(LILIN)
sm.sendNext("We really didn't think it was a problem at first, but then the water just kept getting higher and higher. Soon, all of Rien will be underwater!")
sm.sendSay("#fNpc/1510000.img/stand/0# #fNpc/1510002.img/stand/0# #fNpc/1510005.img/stand/0#\r\nAll the creatures of Rien are working together now... #bThe Penguins, the Malamutes, and the Seals#k... They used to fight all the time, but they've put aside their differences.")
sm.sendSay("They've taken to studying the islands that were most affected. Nobody knows what's causing it yet, but I think they're close.")
if not sm.sendAskYesNo("They could use your help. You'll find them along the #e#bRiena Strait#k#n, if you want to get involved...\r\n\r\n#b#e(If you accept, you'll be automatically moved to the Glacial Observatory.)#n#k"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(141000000)
sm.dispose()
