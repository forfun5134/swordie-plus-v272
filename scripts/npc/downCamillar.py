# Camila (1013201; Npc.wz script downCamillar), held in the Enraged Golem's room (910600000) during Kidnapping of Camila (Evan 22557).
# Once the Golem is down she thanks you (line from GMS footage) and you take her back to Henesys; Chief Stan hands the
# quest in once record 22598 = 2 (22557 Check.img: infoNumber 22598, infoex 2).
KIDNAPPING_OF_CAMILA = 22557
GOLEM_ROOM = 910600000
HENESYS = 100000000

if sm.getFieldID() == GOLEM_ROOM and sm.hasQuest(KIDNAPPING_OF_CAMILA) and not sm.hasMobsInField():
    sm.setSpeakerID(1013201)
    sm.sendNext("You...you rescued me. Thank you... Now, let's get out of here.")
    if not sm.hasQuest(22598):
        sm.startQuest(22598)
    sm.setQRValue(22598, "2", False)  # plain record: the client reads Check.img infoex from it
    sm.warpInstanceOut(HENESYS, 0)
sm.dispose()
