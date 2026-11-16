# 38849 [Heliseum] Mad Scientist Treglow
EDEA = 3001100

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("Treglow was a genius scientist who studied various practical disciplines, especially chemistry. All the Nova recognized his brilliance, but he #rwanted more#k.")
sm.sendSay("#rMagnus#k took advantage of that. He played a long game, supporting Treglow's research to gain his trust. Magnus would send his spies to bring in High Flora books and hard-to-find reagents.")
sm.sendSay("All the while, he was preparing to invade. A few days before he made his move, he gave Treglow a #rcursed reagent#k, telling him it'd be useful. Treglow trusted him completely by that point. He used the reagent in an experiment, and it drove him insane, just like that.")
if sm.sendAskAccept2("Frankly, I thought he'd be dead by now. But it's worse. That broken mind of his is just rotting away in his skull, doing whatever Magnus says. We need his key, but more than that, we need to put him out of his misery."):
    sm.startQuest(parentID)
sm.dispose()
