# 23189 [Verne Mine] Gabrielle's Request 2 - end
execfile("scripts/quest/_verne_mine.py")

line(WONNY, "#face0#What is it? It's not smart to talk to me. People don't like me... Hmm? These are...#t4032768#? Where did you get these? Why are you giving them to me?", True)
sm.completeQuest(parentID)
line(WONNY, "#face0##p2154004# asked you to deliver this to me? How...? Ah, I see. She is fighting for Edelstein, even while imprisoned...")
line(WONNY, "#face0# I am embarrassed of myself... I even joined the Black Wings, telling myself it was for her sake... Yet Gabrielle is far stronger than I am.")
line(WONNY, "#face0#Thank you for this.")
sm.dispose()
