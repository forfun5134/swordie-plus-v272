# Portal script kama_one.
# Oni Forest Perilous Path: Ibaraki studies the tracks.
from net.swordie.ms.connection.packet.field import FieldPacket

IBARAKI = 9111062

sm.addPopUpSay(IBARAKI, 1000, "These tracks weren't left by Oni...  And I've seen this mark before... ", "")
chr.write(FieldPacket.sessionValue("one", "1"))
sm.dispose()
