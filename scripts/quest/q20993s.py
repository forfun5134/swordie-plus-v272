# 20993 [Verne Mine] Why She's Here - start
execfile("scripts/quest/_verne_mine.py")

line(0, "You...can't leave?", True, param=BOX_THOUGHT)
line(GABRIELLE, "#face0#Our town is under the control of the Black Wings. If I were to run away, I suppose things would be better for me...but not for Edelstein.")
line(GABRIELLE, "#face0#What about the town? What about father? The Black Wings would try to exact vengeance.")
line(GABRIELLE, "#face0#So, you see, I can't leave this place. But don't worry. One day, we'll overcome the Black Wings. I just have to be patient and wait for that day.")
line(GABRIELLE, "#face0#This is nothing compared to the struggles of the townspeople. Please...don't waste any more effort.")
line(GABRIELLE, "#face0#I don't want anyone getting hurt on my account. That would just be too much.")
sm.startQuest(parentID)
sm.completeQuest(parentID)
sm.dispose()
