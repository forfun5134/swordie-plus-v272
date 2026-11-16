# 38859 [Heliseum] A Time to Celebrate - start (Edea). The celebration plays in Pantheon and the Downtown Black Market (enter_993167681, enter_993167682).
execfile("scripts/quest/_heliseum_nova.py")

PANTHEON = 993167681

edea("We've prepared a small event to celebrate the ousting of Magnus from Heliseum. I'd like to hold a festival, but... I think it's a little early for that.")
edea("Angelic Buster will be performing for the celebration as well. She gladly agreed despite the small stage.")
if askEdea("Should we go, then? You're the center of this celebration."):
    edea("Let's go!")
    sm.warp(PANTHEON)
sm.dispose()
