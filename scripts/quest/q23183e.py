# 23183 [Verne Mine] Halt! Spy! - end
execfile("scripts/quest/_verne_mine.py")

line(JUN, "#face0#Uh, huh? Hello... What? You came to see me because of Ulrika? Th-then...", True)
sm.completeQuest(parentID)
sm.dispose()
