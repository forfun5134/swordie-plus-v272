# 20994 [Verne Mine] Gabrielle's Request 1 - start
execfile("scripts/quest/_verne_mine.py")

line(GABRIELLE, "#face0#I feel bad being helpless here while the people of Edelstein are struggling and fighting so hard.", True)
line(GABRIELLE, "#face0#Truth is, the Black Wings don't pay me much heed. They have to keep me safe and healthy for me to have value as a hostage.")
if ask(GABRIELLE, "#face0#I can't stand still. I just wish there were something I could do to help the people of Edelstein. Could you help me?"):
    sm.startQuest(parentID)
    line(GABRIELLE, "#face0#Through my eavesdropping, I've learned that most of the robots are protected against hacking. But, unlike the other robots, the chips inside the #o7150004#s won't break even when they are destroyed.", True)
    line(GABRIELLE, "#face0#If you bring me about #b20#k #b#t4032768#s#k, I should be able to find out what's stored inside them.")
sm.dispose()
