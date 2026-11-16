# 23118 Request of the Test Subject 2 - end
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face2#What's going on, #h0#? You're looking a bit more chipper than usual.", True)
line(CLAUDINE, "#face2#Hmm? You're testing #p2151005#'s medicine? You even defeated the #o9300413#? Hold on, let me check your pulse and blood pressure.")
line(CLAUDINE, "#face8#This is a surprise. It's certainly had an effect on your strength and there don't seem to be any side effect, but we shouldn't hasty with that conclusion.")
line(CLAUDINE, "#face8#Hm, this was based on a formula used by the Black Wings? And you became quite strong from it. #p2151005# was a great help, providing us with both this information and this medicine.")
line(CLAUDINE, "#face8#There's much trialing to do, but if it passes, I'll considering administering this medicine to other Resistance members.")
finish(parentID)
sm.dispose()
