# 211060010 Lion King's Castle: Castle Entrance.
# Demon Slayer / Avenger: Von Leon, the Lion King (23272, own record 23272 = 1, selfComplete). The Commander's old
# secret passage from here is blocked up.
if sm.hasQuest(23272) and sm.getQRValue(23272) != "1":
    sm.setQRValue(23272, "1")
    sm.chatScript("Von Leon has blocked up his old secret passage. Complete 'Von Leon, the Lion King' from the quest window.")
