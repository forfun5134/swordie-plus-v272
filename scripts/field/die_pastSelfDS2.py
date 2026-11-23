# 9001041, the Demon's past self (True Awakening, the 4th job)
# Quest record 23206 picks the Demon's 3rd and 4th job quests: "1" shows the Demon Slayer ones (23214, 23215) and "2"
# the Demon Avenger ones (23218, 23219), as Quest.wz Check.img infoex compares the whole value. It is set, never
# appended, since "1;1" matches neither and the next quest never showed up.
DEMON_PATH_RECORD = 23206
path = "2" if 3120 <= chr.getJob() <= 3122 else "1"
if sm.getQRValue(DEMON_PATH_RECORD) != path:
    sm.setQRValue(DEMON_PATH_RECORD, path)
sm.warpInstanceOut(310010000)
