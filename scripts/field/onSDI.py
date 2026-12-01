# Snowy Forest, Slumbering Dragon Island (914100010): arriving on the island after Shipshape (22579) is what lets
# Mir sense the other dragon (quest record 22599 = 1, needed to start Slumbering Dragon Island 22580, Evan).
if sm.hasQuestCompleted(22579) and not sm.hasQuestCompleted(22580) and sm.getQRValue(22599) in (None, "", "0"):
    sm.setQRValue(22599, "1", False)
# Coming out of the cave after the Ice Wall is broken (Secret Organization's Fifth Mission 22588) is when Mir gets
# restless: quest record 22600 = 1, which Dangerous Premonition (22589) needs to start (Check.img infoNumber; its
# text: "When you come out of the cave, Mir seems restless"). 22589 also needs 22588 completed, so the record can be
# set as soon as the wall is broken (22605 = 1), which is when the cave sends the player back here.
if (sm.hasQuestCompleted(22588) or sm.hasQuest(22588) and sm.getQRValue(22605) == "1") \
        and not sm.hasQuest(22589) and not sm.hasQuestCompleted(22589) and sm.getQRValue(22600) != "1":
    sm.setQRValue(22600, "1", False)
