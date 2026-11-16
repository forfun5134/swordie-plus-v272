# 23187 [Verne Mine] An Attempt to Escape - start
execfile("scripts/quest/_verne_mine.py")

line(VON, "#face1#(Pst! Friend! I owe you one! The guards didn't give me a second look with this #t1003134#!)", True)
line(VON, "#face1#(We got in okay, but I don't know what to do next. I can't get #p2154004# out because #b#p2154005##k won't leave her side.)")
if ask(VON, "#face1#(I was thinking, what if you distract #p2154005#? If you can get #p2154005# outside even for just a moment, I'll be able to escape with #p2154004#!)"):
    sm.startQuest(parentID)
    line(VON, "#face1#(Okay, this is how you should distract #p2154005#. Tell him that there is an intruder deep inside the mine.)", True)
    line(VON, "#face1#(Pst! If you defeat the #r#o6150000##k and show about #b30 #t4000608# items#k, he's sure to believe that an intruder broke the robots!)")
sm.dispose()
