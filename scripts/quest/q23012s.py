# 23012 Path of the Wild Hunter - start
execfile("scripts/quest/_edelstein_resistance.py")

line(BELLE, "#face0##b(Belle stretches her arms, readying for action.)#k\r\nI know we've met already, but let me introduce my true self.", True)
line(BELLE, "#face0#I am Belle, Bowman instructor of the Resistance. Ahhh, it is such a treat not to have to pretend I'm frightened of every little thing that walks or crawls, like I do back in town.")
line(BELLE, "#face1#Anyway, you may think you know about Bowmen. You don't! The Bowmen of the Resistance don't stand at a distance, firing arrows like pansies. Ha! Far from it.")
line(BELLE, "#face0#OUR Bowmen are called #bWild Hunters#k, and we're fierce like none other.")
line(BELLE, "#face0#Wild Hunters are #bmounted Bowmen#k. We attack from the backs of our partners, the Jaguars.")
line(BELLE, "#face0#And we fear nothing. Hence, the whole 'wild' part of the name.")
line(BELLE, "#face1#But you don't just get to pick the Wild Hunter life, it has to choose you. And who better a judge than our partners in freedom: the Jaguars.")
line(BELLE, "#face0#If you're going to fight bow and claw as one, you've got to carry that same wild spirit the Jaguars do.")
if confirm(BELLE, BELLE_RESISTANCE, "#face0#If you don't think you've got it, turn back and choose another path. There's plenty of other ways to fight the Black Wings. But if you want to see if you have what it takes, I welcome you to challenge the way of the Wild Hunter."):
    line(BELLE, "#face0#Heh. Good start, newbie. Jaguars don't back down and neither should you.", True)
    line(BELLE, "#face0#But let's find out if you're the real deal or not. When you're ready, come talk to me again.")
    begin(parentID)
sm.dispose()
