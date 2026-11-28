# Ritual Altar (874000017), a scene map after the Mitsuhide duel: Sakuno turns her mana on the ritual, the player
# pulls her out, and Niwa Nagahide carries the wounded Nobunaga away. Mitsuhide slips off too. Plays once (record
# 501104 "rescue"), then the walk out of the fortress (874000018).
execfile("scripts/quest/_asura.py")

if not sm.hasQuestCompleted(WARS_END) or sm.getQRValueByKey(ASURA_RECORD, "rescue") == "1":
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 306  # x -607 to 1106; the player stands at x 116
scene_open(hide=False)
mouri, haruaki, kenshin, shingen, mitsuhide, sakuno, nobunaga = scene_npcs(
    (MOURI, -560, GROUND, False), (HARUAKI, -470, GROUND, False), (KENSHIN, -380, GROUND, False),
    (SHINGEN, -290, GROUND, False), (MITSUHIDE, -60, GROUND, False),
    (SAKUNO, 420, GROUND, False), (ODA_NOBUNAGA, 700, GROUND, True))
scene_reveal()

say(MITSUHIDE, "Argh... Perhaps I've grown lax in my training.", True)
say(HARUAKI, "Princess Sakuno and Oda's mana are combining to form some kind of vortex! At this rate, they'll both be killed in the resulting explosion!")
me("I'll save her!", SAKUNO)
say(SAKUNO, "Stay where you are!")
say(SAKUNO, "It's just as Haruaki says... I intend to finally end this!")
say(SAKUNO, "My fight may end here... But we will finally win the war!")
say(SAKUNO, "#h0#... It's time I sacrificed for #emy#n people...!")
me("#eI can't let you do this!#n", SAKUNO)

sm.blind(True, 255, 0, 0, 0, 300)
sm.sendDelay(1800)
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(1000)

me("Argh... the princess. Is she all right?!", SAKUNO, True)
say(SAKUNO, "#h0#...")
say(ODA_NOBUNAGA, "Y-you insolent pest... How dare you interfere with the ritual...?!")
say(ODA_NOBUNAGA, "Ugh... nngh!")
niwa = scene_npcs((NIWA_NAGAHIDE, 860, GROUND, True))[0]
sm.sendDelay(600)
say(NIWA_NAGAHIDE, "Stand down, Nobunaga. Your injuries are severe.", True)
say(SHINGEN, "I-is that...?")
say(NIWA_NAGAHIDE, "With the current state of your body... I believe falling back for now would be the wisest move.")
say(ODA_NOBUNAGA, "No! Not with victory so close...!")
say(NIWA_NAGAHIDE, "You've certainly achieved at least half of what you intended here. Please allow me to escort you from this place.")
sm.sendNpcController(nobunaga, False)
sm.sendDelay(800)

say(MITSUHIDE, "#bNagahide#k... You still live? How have you managed to stay hidden for so long?", True)
say(NIWA_NAGAHIDE, "Were you really defeated by that weakling there? Perhaps you're getting old.")
say(MITSUHIDE, "Ha, and whose plans were just foiled once again by that 'weakling'?")
say(NIWA_NAGAHIDE, "Mitsuhide, you still only see one move ahead. I suppose that's why you could never beat me in a game of shogi.")
say(NIWA_NAGAHIDE, "I worked fairly hard to see it constructed, and I was quite fond of it... But an inconvenience is all this is.")
say(NIWA_NAGAHIDE, "They call you #h0#, do they not...? #h0#, one day I will repay you for this setback. Consider it a promise.")
say(MITSUHIDE, "I should have suspected the name Fort Asura and its ugly design were both your middling handiwork.")
say(NIWA_NAGAHIDE, "As much as I enjoy this repartee, I'll deal with you later, Mitsuhide.")
say(MITSUHIDE, "Are you planning to give that honor to #bKatsuie#k, like a good lapdog?")
say(NIWA_NAGAHIDE, "I intend to let you lick your wounds. There is no joy for a warrior in putting down an injured cur.")
say(MITSUHIDE, "You call yourself a warrior when you never go anywhere without guards? And I see they've increased in number.")
say(MITSUHIDE, "If you are a true warrior, why don't you fight me one-on-one?")
say(NIWA_NAGAHIDE, "Ha... Talk all you like. But for your own sake, I hope you recover quickly.")
say(NIWA_NAGAHIDE, "Because you've made many enemies here in Maple World who all want your head.")
say(NIWA_NAGAHIDE, "And if you're going to die, you should at least put up a fight.")
say(KENSHIN, "Enough banter! #bNiwa Nagahide#k of the Four Heavenly Kings of Oda Nobunaga, prepare to die by my blade!")
say(NIWA_NAGAHIDE, "As much as I'd enjoy fighting all of you, I'm afraid it will have to wait until next time.")
sm.sendNpcController(niwa, False)
sm.sendDelay(800)

say(KENSHIN, "Ugh, only a coward boasts while running away!", True)
say(MOURI, "I'll send a few scouts to pick up his trail. We should hear something before long.")
say(KENSHIN, "As for the cunning #bAkechi Mitsuhide#k... We should clap him in irons for his treachery.")
say(MOURI, "I've already given the order--")
sm.sendNpcController(mitsuhide, False)
sm.sendDelay(800)
say(MOURI, "Wh-what?! He vanished?! Hurry and find him!", True)
say(HARUAKI, "Generals, our first priority is the health of Princess Sakuno and #h0#...")
say(HARUAKI, "For now, let us hurry back to our encampment and tend to all of our wounded.")

sm.setQuestEx(ASURA_RECORD, "rescue", "1")
scene_close([mouri, haruaki, kenshin, shingen, sakuno], ESCAPE_RUN)
sm.dispose()
