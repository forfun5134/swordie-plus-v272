# 23110 Eliminate the Patrol Robots - start
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face2#Your first mission will not be difficult. Since you're still quite green, I am assigning you a support task. Have you ever ventured out of the portal #bon the far east#k side of Edelstein?", True)
line(CLAUDINE, "#face2#There are #o1150000#s patrolling the #b#m310030000##k, monitoring people. The town is under constant surveillance. This is not to be tolerated.")
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face2#Your mission is to destroy those #r#o1150000#s#k and bring back the #t4000598#s which they use to store their recordings."):
    begin(parentID)
    line(CLAUDINE, "#face2#Eliminate #r10 #o1150000# enemies#k and bring me #b10 #t4000598# items#k. That should be enough to figure out who in town the Black Wings suspect of plotting against them. We're counting on you.", True)
sm.dispose()
