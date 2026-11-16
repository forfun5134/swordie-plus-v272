# 23181 [Verne Mine] Maybe They Will Pass It On - end
execfile("scripts/quest/_verne_mine.py")

line(BAVAN, "#face0#You're...#p2153003#, right? No? Well, no matter. What brings you here? Hey, what's in the box? Let's take a lookie.", True)
line(BAVAN, "#face0#Oh, old #p2152006# must've sent another package. Thanks to him, I never run out of food!")
line(BAVAN, "#face0##fc0xFFbfbfbf#(#p2152016# dumps the contents out of the box.)")
line(BAVAN, "#face0##fc0xFFbfbfbf#(He starts to munch on some of the food and slips the money into his pocket.)")
line(BAVAN, "#face0#Mm, tasty. Despite losing his job to #p2152007#, that old man still seems quite loaded. And what's this? Clothes?")
sm.completeQuest(parentID)
line(BAVAN, "#face0#Bah. I don't need these clothes. Can't spend them or eat them, and they aren't exactly my style.")
sm.dispose()
