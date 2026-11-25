# Operation Ultima (Event List 4/0, Participate): its story quest and the Ultima windows
# (GMS 2026-11-19 14:52:19-35: the three lines, 103101 s=1;rMap=450001005, OPEN_UI 1794 and 1795).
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

# GMS shows "Quest complete! [Operation Ultima] Start." here; the completed quest is what hides the 4/0 entry
# and makes the sub-events (4/1, 4/2, ...) appear.
sm.completeQuestNoCheck(103101)

sm.openUI(1794)
sm.openUI(1795)
