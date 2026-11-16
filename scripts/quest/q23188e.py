# 23188 [Verne Mine] I Can't Escape - end
execfile("scripts/quest/_verne_mine.py")

from net.swordie.ms.constants import JobConstants

line(GABRIELLE, "#face0#...", True)
if JobConstants.isCygnusKnight(sm.getChr().getJob()):
    line(0, "Why did you not leave with #p2153003#?", param=BOX_THOUGHT)
else:
    line(0, "I'm surprised you're still here. Didn't #p2153003# come to get you?", param=BOX_THOUGHT)
line(GABRIELLE, "#face0#Ah, I thought it was strange that Von made it so far into the mines by himself. Thank you for helping him.")
line(GABRIELLE, "#face0#But I can't run away.")
sm.completeQuest(parentID)
sm.dispose()
