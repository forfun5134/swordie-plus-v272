# 100040000 Golem's Temple Entrance, scr00 (the door with the puppet on top, at the east end of the map):
# - the Puppeteer's hideout, for Traces of the Puppeteer (Aran 21734)
# - the Black Wings' old meeting room, for Luminous' ritual: The Ceremony (25555) and Secret Ritual (25584).
#   Entering it sets the record the quest checks (enter_q25555 / enter_q25584).
# - the Abandoned Hideout Entrance, for Xenon's Black Wings on the Move (23676) / The Secrets of the Puppeteer (23677)
if sm.hasQuest(21734):
    sm.warpInstanceIn(910510202, 0)
elif sm.hasQuest(25555):
    sm.warpInstanceIn(910600200, 0)
elif sm.hasQuest(25584):
    sm.warpInstanceIn(910600201, 0)
elif sm.hasQuest(23676) and not sm.hasQuestCompleted(23677):
    # Black Wings on the Move (Xenon): the Abandoned Hideout Entrance, whose out00 leads back to this door
    sm.warp(910600300, 0)
elif sm.hasQuest(22556):
    # Chief Stan's Request (Evan): trying this door is the visit Stan asks about (record 22598 = 1; Kidnapping of
    # Camila (22557) uses the same record = 2). The line is GMS's.
    if not sm.hasQuest(22598):
        sm.startQuest(22598)
    # as a plain quest record, the way the client reads Check.img infoex (as for Water Trade's 23131); sent every time
    # so a record set the old way reaches the client too
    sm.setQRValue(22598, "1", False)
    sm.setPlayerAsSpeaker()
    sm.sendNext("Mysterious Doll is in the building.. But it looks like the door is locked from the inside. "
                "Go back to #bChief Stan#k and explain the situation.")
elif sm.hasQuest(22559) and not sm.hasItem(4032466):
    # Eliminate the Golems (Evan 22559): Stan sends you "beyond the door with the strange doll" to defeat the
    # Enraged Golems and bring back the doll; beyond it is the Abandoned Hideout (910600010)
    sm.warpInstanceIn(910600010, 0)
else:
    sm.chat("There is nothing to see here.")
sm.dispose()
