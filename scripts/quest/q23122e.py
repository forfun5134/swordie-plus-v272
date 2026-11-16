# 23122 Abuses of the Black Wings - end
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face2##h0#? What are you doing here? I don't have a mission for you. You have something to tell me?", True)
line(0, "#fc0xFFbfbfbf#(You explained that the thieves you met at #m310000010# were carrying a #t4032745#.)", param=BOX_THOUGHT)
line(CLAUDINE, "#face1#So it's true... I'd heard rumors of thieves flashing #t4032745#s, but we hadn't confirmed it yet. ")
line(CLAUDINE, "#face1#You're right, #h0#. Those thieves were either Black Wings in disguise or being paid by them to attack people.")
line(CLAUDINE, "#face0#I can't believe they're stealing from people, as if taking control of the Council and taxing us to death weren't enough.")
line(CLAUDINE, "#face0#We can't go on like this forever. We have to find a way to defeat the Black Wings and secure Edelstein.")
finish(parentID)
line(CLAUDINE, "#face2#And to have any chance at that, we'll need you on our side. Please, keep fighting as part of the Resistance.", True)
sm.dispose()
