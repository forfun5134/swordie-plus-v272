# 38851 [Heliseum] Breaking and Entering - start (Edea)
execfile("scripts/quest/_heliseum_nova.py")

if askEdea("I don't know what's going on, but it doesn't change anything. The reclamation of the castle must continue, so just ignore what we don't understand here and keep pressing forward."):
    edea("The west side of the castle consists of three floors. If Victor is alive, he'll be in the workshop on the top floor. Get to that workshop, and if anything gets in your way, you know what to do.")
    edea("When you get to the workshop entrance, don't go in right away. #bPeek through the door first#k and see if he's in there.")
    sm.startQuest(parentID)
sm.dispose()
