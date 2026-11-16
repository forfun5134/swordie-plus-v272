# 23180 [Verne Mine] Albert's Daughter - end
execfile("scripts/quest/_verne_mine.py")

line(ALBERT, "#face0#Oh, you brought back #t4032757#... Thank you very much!", True)
sm.completeQuest(parentID)
line(ALBERT, "#face0#Her clothes are here but #p2154004# is so far away...")
line(ALBERT, "#face0#No, I have no time for tears. I need to get these clothes to that one Watchman.")
sm.dispose()
