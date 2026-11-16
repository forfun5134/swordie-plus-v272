# 38853 [Heliseum] Three Keys - start (Edea). The talk goes on in the Temporary Treatment Room (enter_993167504), which starts the quest.
execfile("scripts/quest/_heliseum_nova.py")

NOVA_SOLDIER = 3001130
TREATMENT_ROOM = 993167504

edea("Well, we have all three keys. If we put them together, we can get to the throne.")
you("#bThree? I only got two, right?")
edea("Right. #bI have the last one#k. I'm one of the three guardians, the one in the middle.")
you("#b...! ")
edea("Combining the keys... is a job meant for all three guardians, so it might take some time when it's just me.")
edea("In the meantime, the enemy troops...")
chat(NOVA_SOLDIER, "Edea! There's an emergency!")
edea("What's the matter?")
chat(NOVA_SOLDIER, "Piston was wounded inside the castle! You're going to need to get over there, now!")
if askEdea("Let's go."):
    sm.warp(TREATMENT_ROOM)
sm.dispose()
