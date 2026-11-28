# 65922 Training in the Yard - Shang Xuan. That's Just My Two Pills starts it (q65921e); this start is only reached
# after giving it up, and the drill hall scene (q65922e) plays it
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    sm.startQuest(parentID)
sm.dispose()
