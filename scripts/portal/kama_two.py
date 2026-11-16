# Portal script kama_two.
# Oni Forest Perilous Path: Ibaraki has seen the mark before.
from net.swordie.ms.connection.packet.field import FieldPacket

IBARAKI = 9111062

sm.addPopUpSay(IBARAKI, 1000, "I've seen this before. Where was it? ", "")
chr.write(FieldPacket.sessionValue("two", "1"))
sm.dispose()
