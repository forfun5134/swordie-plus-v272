# Stormy Forest : White Mage's Trail 3 (302050300), next00
from net.swordie.ms.connection.packet import UserPacket
ARIN_RECORD = 32628
FINAL_FOREST = 302050400

if sm.hasMobsInField():
    chr.write(UserPacket.scriptProgressMessage("Eliminate all monsters and chase down the White Mage."))
    sm.systemMessage("Please eliminate all monsters in the field first.")
else:
    sm.setQuestEx(ARIN_RECORD, "check1", "clear")
    sm.warpInstanceOut(FINAL_FOREST, 0)
sm.dispose()
