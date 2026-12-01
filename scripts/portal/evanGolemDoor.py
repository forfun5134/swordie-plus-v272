# 100020200 Windflower Forest, east00: the way to the Golem's Temple Entrance.
# Kidnapping of Camila (Evan 22557): the Golem that took Camila waits just past this door, in a copy of the
# entrance of its own (910600000, Enraged Golem). Talking to Camila (npc/downCamillar) after defeating it sets record 22598 = 2.
if sm.hasQuest(22557) and sm.getQRValue(22598) != "2":
    sm.chatScript("Rescue Camila from the Golem!")
    sm.warpInstanceIn(910600000, 0)
    # modernms, from GMS footage: a 10-minute limit (back to the map's forcedReturn, Windflower Forest) and Camila
    # standing just right of the Golem. Map.wz places only the Golem, so she's spawned here: 1013201, the Camila among
    # the Evan story NPCs. Talking to her once the Golem is down ends it.
    sm.setInstanceTime(10 * 60, 100020200)
    sm.spawnNpcIfAbsent(1013201, 445, 305)  # the lower floor, where the Golem stands
else:
    sm.warp(100040000, 3)
sm.dispose()
