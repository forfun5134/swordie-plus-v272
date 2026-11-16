# 23184 [Verne Mine] Please Find My Little Brother - end
execfile("scripts/quest/_verne_mine.py")

line(VON, "#face0#Why are you bothering me? Do you need something? If so, talk quickly. I'm very busy. Huh? #p2152008# sent you?", True)
sm.completeQuest(parentID)
line(VON, "#face0#Heh, that coward! He didn't want to come with me, so why does he care where I went? I'm not returning until I rescue #p2154004#, so you can stop trying to convince to go home!")
sm.dispose()
