# 23117 Request of the Test Subject 1 - start
execfile("scripts/quest/_edelstein_resistance.py")

line(VITA, "#face10#Speaking of, I can probably help make medicine! I didn't have much to do back in the lab, so I watched the Black Wings make all kinds of things.", True)
line(0, "Resistance members could always use some extra medicine. I think that would be really helpful.", param=BOX_THOUGHT)
line(VITA, "#face10#You really think so? The only thing is...I don't really know what the Black Wings were making. What if it ends up being something dangerous?")
line(0, "Well, you won't know until you try, right? Go ahead and give it a shot!", param=BOX_THOUGHT)
if accept(VITA, VITA_RESISTANCE, "#face10#Yes. You're right! I shouldn't worry when I haven't even made the medicine yet, right? So, would you help me? I don't feel like I can bother the others with this yet..."):
    line(VITA, "#face10#From what I could tell, the medicine contained #t4000600#s. Can you hunt #r#o1150002# enemies#k and bring me #b15 #t4000600# items#k? I hope I'm not asking too much...", True, BOX)
    line(VITA, "#face10#I hear #o1150002#s live somewhere nearby. Maybe there's a #b#m310030110##k or something near the Strolling Path?", param=BOX)
    begin(parentID)
sm.dispose()
