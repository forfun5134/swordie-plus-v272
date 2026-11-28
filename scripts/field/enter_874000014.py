# Honnou-ji (874000014), the flashback: Nobunaga orders the first Demon King ritual and Mitsuhide questions him.
# Then the stone wall below the shrine (874000013).
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(ODAS_AWAKENING):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 51  # x -720 to 1080; a low dais sits at x -168 to 167
scene_open()
objs = scene_npcs((MORI_RANMARU, -420, GROUND, False), (PAST_MITSUHIDE, -280, GROUND, False),
                  (PAST_NOBUNAGA, 300, GROUND, True), (NOHIME, 450, GROUND, True))
scene_reveal()

say(PAST_NOBUNAGA, "I'm telling you to prepare a ritual to summon the #rDemon King of the Sixth Heaven#k into my body.", True)
say(PAST_MITSUHIDE, "Forgive my ignorance, but... The entire world already trembles beneath your might. Why go to such lengths to obtain more power?")
say(PAST_NOBUNAGA, "What's more difficult than bringing an entire nation to heel is to maintain that dominance. How could you not know that?")
say(PAST_NOBUNAGA, "The fools will inevitably revolt once more seeking to take back what they think belongs to them...")
say(PAST_NOBUNAGA, "If I become the new #rDemon King#k, who will dare to stand against my power?")
say(PAST_MITSUHIDE, "...My lord, I followed you to war, never doubting, never questioning.")
say(PAST_MITSUHIDE, "I believed that it would take a war to end all conflict.")
say(PAST_MITSUHIDE, "I never thought after doing all this we'd still find ourselves preparing for another war...")
say(MORI_RANMARU, "I'll make the necessary preparations for the ritual, sir! I've already made sure our #bsacrifice#k is ready.")
say(PAST_NOBUNAGA, "Very good.")
say(MORI_RANMARU, "Just leave it to me, my lord!")
say(PAST_MITSUHIDE, "Sacrifice...? #bThe girl#k... Hah. So that's what all this was about.")
say(PAST_MITSUHIDE, "You asked us to bring the girl back alive, rather than allowing to eliminate the entire treasonous Matsuyama family, root and branch...")
say(PAST_MITSUHIDE, "But she was never just a hostage. You needed her.")
say(PAST_NOBUNAGA, "What I #eneed#n is the Demon King's power. Not a general who asks useless questions.")
say(PAST_NOBUNAGA, "I've heard enough. You're dismissed!")

scene_close(objs, HONNOUJI_WALL_SCENE)
sm.dispose()
