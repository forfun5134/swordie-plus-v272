# Operation Ultima (Event List tab 4, row 0, Participate): its story quest and the Ultima windows
# (GMS sends three lines: 103101 s=1;rMap=450001005, OPEN_UI 1794 and 1795).
from net.swordie.ms.connection.packet import EventListPacket
if not sm.hasQuestCompleted(103101) and not sm.hasQuest(103101):
    sm.startQuestNoCheck(103101)
sm.setQRValue(103101, "s", "1")
sm.setQRValue(103101, "rMap", "450001005")

sm.sendNext("The High Flora are up to something. We have to move now.")
sm.sendNext("Listen. I need help from you and the Maple Alliance... And even that might not be enough, for what we're facing.\r\n"
            "#b(* The Operation Ultima event is related to the story occurring after Lv. 295.)")
sm.sendSay("All of the #r#eOperation Ultima#n#k events will be started at once.\r\n"
           "#b#fUI/UIEventList.img/icon/197# [Check In Event] Ultima Report\r\n"
           "#fUI/UIEventList.img/icon/202# [Hunting Event] Shadow Supplies\r\n"
           "#fUI/UIEventList.img/icon/205# [Level-Up Event] Etherion Relics\r\n"
           "#fUI/UIEventList.img/icon/204# [Boss Event] Shadow Bounties\r\n"
           "#fUI/UIEventList.img/icon/210# [Mini-Game] Specter Blast")

# GMS shows "Quest complete! [Operation Ultima] Start." here; the completed quest is what hides the row 0 entry
# and makes the sub-events (rows 1, 2, ...) appear.
sm.completeQuestNoCheck(103101)
if not sm.hasQuestCompleted(102982):
    # 102982 "[Check In Event] Ultima Report" gates the Training Report row; completing 103101 satisfies its check
    sm.completeQuestNoCheck(102982)
# the Event List keeps the rows it worked out when it was opened; asking for it again shows the sub-events now
chr.write(EventListPacket.invalidate())

sm.openUI(1794)
sm.openUI(1795)
