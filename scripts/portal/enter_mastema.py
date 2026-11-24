# Hidden portal by the fountain in Edelstein Park 2 (310020100) to Mastema's room (931050110).
# Quest record 23206 picks the Demon's 3rd and 4th job quests: "1" shows the Demon Slayer ones (23214, 23215) and "2"
# the Demon Avenger ones (23218, 23219), as Quest.wz Check.img infoex compares the whole value. It is set, never
# appended, since "1;1" matches neither. It goes to the client as both the quest record and the ex record, as
# Mastema's quest list reads the quest record (from knightranger, MR !22).
DEMON_PATH_RECORD = 23206
path = "2" if 3120 <= chr.getJob() <= 3122 else "1"
sm.createQuestWithQRValue(DEMON_PATH_RECORD, path, False)
sm.updateQRValue(DEMON_PATH_RECORD, True)

if sm.hasQuest(23210):
    sm.warpInstanceIn(931050100)
elif sm.hasQuest(23211):
    sm.warp(931050110)
elif sm.hasQuest(23213) or sm.hasQuestCompleted(23213):
    sm.warp(931050110, 1)
