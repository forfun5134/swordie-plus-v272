# 23184 [Verne Mine] Please Find My Little Brother - start
execfile("scripts/quest/_verne_mine.py")

line(JUN, "#face0#Um, have you seen a boy named #p2153003# around", True)
line(JUN, "#face0#He's my brother and he's been missing for a few days now. He left this strange note behind. Take a look.")
line(JUN, "#face0##bDear #p2152008#,\nI won't return until I rescue #p2154004# so don't look for me! \n              Your Cool Brother, #p2153003##k")
line(JUN, "#face0#What is he talking about? Rescue #p2154004#... The adults said that #p2154004# went on a trip.")
if ask(JUN, "#face0#If you happen to see #p2153003#, can you please tell him to come home?"):
    sm.startQuest(parentID)
    line(JUN, "#face0##b#p2153003##k probably went towards the #bmine#k... If #p2154004# didn't really go on a trip, she's probably there, since that's THEIR headquarters.", True)
    line(JUN, "#face0#Ah, never mind. In any case, there are a lot of monsters on the way to the mine, so be careful.")
sm.dispose()
