# 23003 Request from a Doctor - end
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face11#Thank you. All of the city's medical supplies were confiscated, so I was running low. What are we going to do when we run out of #t2022712#s?\r\n", True)
quiz(CLAUDINE, CLAUDINE_NPC, "#face11#*sigh* Anyway, I'm curious what you think. What is the most important thing citizens of Edelstein can do to stay healthy?\r\n#b#L0#Maintain a healthy diet and exercise regularly.#l\r\n#L1#Take lots and lots of meds.#l\r\n#L2##rCreate an environment that minimizes chances of illness and injury.#k#l", 2, {})
line(CLAUDINE, "#face11#Correct! Above all else, it's important to live in an environment that can prevent or minimize injury and illness.", True)
line(CLAUDINE, "#face11#But Edelstein is far from that ideal right now. We never know who'll get hurt because of the blasted--ahem.")
line(CLAUDINE, "#face11#How about paying #b#p2152002##k the #bstreet sweeper#k a visit next? ")
line(CLAUDINE, "#face11#He's a very busy man.")
sm.completeQuest(parentID)
sm.dispose()
