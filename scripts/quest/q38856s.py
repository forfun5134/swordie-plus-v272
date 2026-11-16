# 38856 [Heliseum] Counterattack - start (Edea). Sends you to the castle's 1st floor.
execfile("scripts/quest/_heliseum_nova.py")

FIRST_FLOOR = 993167640

edea("Hm. So Piston's been injured. That's not ideal, but not everything is doom and gloom.")
edea("Long story short, after we got that info about Velderoth, we were able to figure out when the Specters are planning to attack.")
you("#b...! ")
edea("Of course we have no intention of sitting on our hands. Once Tiron returns from scouting, we'll launch our counterattack.")
edea("If we're successful, we'll deal a serious blow to Magnus. But in order to do that, we'll need your help. Can I count on you?")
if askEdea("Ready to go?"):
    sm.startQuest(parentID)
    sm.warp(FIRST_FLOOR)
sm.dispose()
