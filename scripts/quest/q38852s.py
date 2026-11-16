# 38852 [Heliseum] Melancholy Victor - start (Edea)
execfile("scripts/quest/_heliseum_nova.py")

edea("First we need to find the guardian key. With or without Victor, it might still be in the workshop.")
if askEdea("Will you go there and look for it?"):
    sm.startQuest(parentID)
sm.dispose()
