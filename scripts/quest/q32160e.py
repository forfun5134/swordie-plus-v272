# 32160 [Riena Strait] Get it Strait - end
LILIN = 1201000

sm.setSpeakerID(LILIN)
if sm.hasQuestCompleted(22784) or sm.hasQuest(22784):
    sm.sendNext("Welcome, it's nice to meet you. I'm Lilin, a resident of Rien.")
    sm.sendSay("Three Moon sent you, right? Since you already know why you're here, let me get straight to the point.")
else:
    sm.sendNext("Welcome, it's nice to meet you. I'm Lilin, a resident of Rien. I'll get straight to the point.")
sm.completeQuest(parentID)
sm.sendSayOkay("The glaciers around #bRien#k seem to be under attack! The water level's getting scary...")
sm.dispose()
