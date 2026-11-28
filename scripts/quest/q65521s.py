# 65521 [The Asura Crisis] Yokai Advance - start (Tsuchimikado Haruaki): a shortcut to the retreating Oda soldiers
execfile("scripts/quest/_asura.py")

say(HARUAKI, "#h0#, before you go storming into the heart of the enemy stronghold, it's imperative we recover the #bthe Five Elements#k.", True)
say(HARUAKI, "The #bpower of the Five Elements#k is an essential force in maintaining balance of Zipangu. #rOda Nobunaga#k must pay for stealing it for his own selfish purposes.")
me("I understand. What would you have me do?")
say(HARUAKI, "Our Yokai allies have managed to slow the retreat of the Oda soldiers who raided the Mushroom Shrine.")
say(HARUAKI, "I will open a shortcut for you. Go forth and #rdefeat the Oda Soldiers#k.")
if not ask(HARUAKI, "Very good. Do you want to depart immediately?"):
    sm.dispose()
sm.startQuest(parentID)
sm.warpInstanceIn(YOKAI_ADVANCE, 0)
sm.dispose()
