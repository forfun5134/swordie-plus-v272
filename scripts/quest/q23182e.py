# 23182 [Verne Mine] Wonny's Dilemma - end
execfile("scripts/quest/_verne_mine.py")

line(WONNY, "#face0##p2152016# mentioned this. This is #t4032757#, right? #bHand it over and I'll deliver it.#k", True)
line(WONNY, "#face0#I'm the liaison between Edelstein and the Black Wings Headquarters, so I ought to be able to get the cloak delivered.")
line(WONNY, "#face0#Can't guarantee they'll let me in that far since I'm not a high-ranked member yet, but better than nothing, right?")
sm.completeQuest(parentID)
line(WONNY, "#face0#Wow... I haven't seen this outfit in a long time. Yes, I remember her wearing this when we took that picture in front of the Clocktower...")
line(WONNY, "#face0#I'll do my best to get these to her. Now...you'd better move on. It wouldn't be good for either of us if we're seen talking for too long.")
sm.dispose()
