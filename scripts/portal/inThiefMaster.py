# 223010100
# The Truth Cannot Be Hidden (2639, Dual Blade story) is handed in to the Dark Lord once record 2644 is "1", which the
# official scene in his room sets. A plain quest record (ex False): the client reads Quest.wz's check from that.
if sm.hasQuest(2639):
    sm.createQuestWithQRValue(2644, "1", False)
sm.warp(103000003, 3)
sm.dispose()
