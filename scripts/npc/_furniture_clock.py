# The clocks' furniture scripts (onInteract furniture_<item>): GMS 272.3 (packet capture 2026-11-22, recording-clock,
# the Simple Wooden Clock) shows the time as a large white message (PROGRESS_MESSAGE_FONT: font 3, size 30, white,
# "HH:mm:ss") and plays Sound/Field.img/MiniParty/Timer. GMS showed its server time; this shows the server's (the
# reset zone's, the clock the client is given). The Papulatus and Von Bon clocks weren't captured: they do the same.
from net.swordie.ms.connection.packet import UserPacket
from net.swordie.ms.enums import ProgressMessageFontType, ProgressMessageColourType
from net.swordie.ms.util import FileTime
from java.time import LocalTime
from java.time.format import DateTimeFormatter

now = LocalTime.now(FileTime.clientZone()).format(DateTimeFormatter.ofPattern("HH:mm:ss"))
chr.write(UserPacket.progressMessageFont(ProgressMessageFontType.Normal2, 30, ProgressMessageColourType.White, 0, now))
sm.playSound("Sound/Field.img/MiniParty/Timer", 100)
sm.dispose()
