# 20995 [Verne Mine] In the Back of My Mine - end
execfile("scripts/quest/_verne_mine.py")

line(BUCK_TEETH, "#face0#Hey, you!", True)
line(BUCK_TEETH, "#face0#Yeah, you! The slugabed with a blank look their face!")
sm.completeQuest(parentID)
sm.dispose()
