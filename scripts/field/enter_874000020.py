# Fort Asura Interior (874000020), a scene map: Shingen corners the wounded Mitsuhide, offers him a place among the
# Sengoku Warriors and is cut down when he refuses. Yukimura finds him. Part of 65538 Chaos and Reason, which Haruaki
# completes at the camp (enter_874000050).
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(CHAOS_AND_REASON):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 155  # x -654 to 1146
scene_open()
mitsuhide, shingen = scene_npcs((MITSUHIDE, -300, GROUND, False), (SHINGEN, 200, GROUND, True))
scene_reveal()

say(SHINGEN, "Just how far did you think you were going to get with that tattered body of yours, Mitsuhide?", True)
say(MITSUHIDE, "Ha, if it isn't Takeda. My injuries are no more severe than the bite of a wild dog.")
say(MITSUHIDE, "But let us speak of more important things. You saw through my disguise early on, didn't you? I could feel it in your gaze.")
say(SHINGEN, "A shepherd recognizes a wolf among his flock, even in the clothing of a sheep.")
say(MITSUHIDE, "I'm surprised you didn't turn me in to be executed. After all, I was the one who abducted your precious princess cut down the Matsuyama family.")
say(MITSUHIDE, "Oh, is that it then? Are you here for my head now that I've outlived my usefulness?")
say(SHINGEN, "Return to base with me. I will plea with Princess Sakuno and the other generals to spare your life.")
say(MITSUHIDE, "Hmph... What could that possibly achieve?")
say(SHINGEN, "However, during this time of crisis you have shown yourself capable of cooperating with us and fighting for the greater good.")
say(SHINGEN, "Join us. Not as 'Kengo' but under your true name. Let us work together to finally end Nobunaga.")
say(MITSUHIDE, "I already gave you my answer long ago. A wolf cannot form a pack with a tired old horse..")
say(SHINGEN, "...Then you leave me no choice.")
say(SHINGEN, "Thanks to your actions, Princess Sakuno, and #h0# are at death's door. You deceived our people, and led them into harm's way.")
say(SHINGEN, "For these crimes, the punishment is death!")
say(MITSUHIDE, "Takeda...")

# the clash: one stroke, and Shingen is down
sm.blind(True, 255, 0, 0, 0, 200)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 400)
sm.sendDelay(600)

say(SHINGEN, "Ugh...!", True)
say(MITSUHIDE, "The world is not black and white. Your rigid convictions will be the death of you.")
say(SHINGEN, "...You should sleep with one eye open. Your life is in great danger.")
say(MITSUHIDE, "Hahaha, you are the one who lies defeated. The only one in danger is you, Takeda.")
say(SHINGEN, "Ever since arriving in Maple World you've cause nothing but trouble.")
say(SHINGEN, "You are playing with fire. Sooner or later, you're bound to get burned.")
say(SHINGEN, "I can't believe that all the damage you've caused is simply for your own amusement... What are you really after?")
say(MITSUHIDE, "I supposed you've earned the truth, Takeda.")
say(MITSUHIDE, "I want them all to #rdestroy each other#k.")
say(MITSUHIDE, "You can't have a war if there's no one left to fight it.")
say(MITSUHIDE, "No matter a leader's reasons for going to war, the minute the objective is achieved, they come up with a new one. There is no end to greed.")
say(MITSUHIDE, "Well, I suppose your princess is the exception.")
say(MITSUHIDE, "#r#eAny who pursue war make themselves my enemies.#n#k Remember that.")
say(SHINGEN, "Mitsuhide!")

sm.sendNpcController(mitsuhide, False)
sm.sendDelay(800)
yukimura = scene_npcs((SANADA_YUKIMURA, -400, GROUND, False))[0]
sm.sendDelay(600)
say(SANADA_YUKIMURA, "Master Shingen! What happened?", True)
say(SHINGEN, "...Ah, I was bitten by a wolf.")
say(SANADA_YUKIMURA, "A wolf? Like, the animal? What would a wolf be doing here?")
say(SHINGEN, "Haha, don't just stand there, help me up!")

scene_close([shingen, yukimura], SAKUNOS_CAMP)
sm.dispose()
