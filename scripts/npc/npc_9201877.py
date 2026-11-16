# I-BA (9201877) in the Hologram Projection Room: the Battlesim window once the Battlesim tutorial is done
# (GMS v272 Quanah World Bosses 22:00:01.055).
QUANAH_TUTORIAL = 69469

if sm.getQuestEx(QUANAH_TUTORIAL, "TutoDungeon") == "1":
    sm.battlesimWindow()
sm.dispose()
