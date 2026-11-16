# 23108 The First Mission - end
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face8#Greetings, #h0#! My name is #p2151003#, and I am in charge of Resistance mission assignments. It's strange seeing you here instead of in town...", True)
line(CLAUDINE, "#face2#I'm qualified to be a Thief Job Instructor, but I've settled for this position, since the Resistance doesn't actually train Thieves.")
line(CLAUDINE, "#face8#In any case, since I'm in charge of missions, you'll be seeing me more often than even #p2151002#, your Job Instructor. Now, let's drive those Black Wings out of our territory.")
# The record 23129 = 1 opens Eliminate the Patrol Robots (23110 Check.img infoNumber/infoex), set just before the
# completion as GMS does and as the Blaster's First Mission (q23171e) already does.
sm.createQuestWithQRValue(23129, "1")
finish(parentID)
sm.dispose()
