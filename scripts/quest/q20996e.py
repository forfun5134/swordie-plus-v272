# 20996 [Verne Mine] Digging Deeper - end
execfile("scripts/quest/_verne_mine.py")

line(GABRIELLE, "#face0#What? Am I #p2154004#? Yes. I'm #p2154004#. And yes, my father is #p2152006#, the Council President of Edelstein.", True)
line(GABRIELLE, "#face0#Why are you asking? Has something happened? Have the Black Wings finally decided to execute me? What? My father wants me to have something?")
line(GABRIELLE, "#face0#Oh, I see. My father tried to send me something, but you couldn't deliver. That's okay.")
line(GABRIELLE, "#face0#I'm glad to hear that he is doing okay. I've been worried about him.")
sm.completeQuest(parentID)
sm.dispose()
