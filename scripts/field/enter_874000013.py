# Honnou-ji (874000013), the flashback's end: Princess No warns Mitsuhide off. Then back to the altar, where Kengo
# shows his true face (874000016).
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(ODAS_AWAKENING):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

# the shrine steps climb the west edge (y 35 at x -539); the ground is y 114 with a ledge at y 71 (x 152 to 318)
scene_open()
objs = scene_npcs((NOHIME, -505, 35, False), (PAST_MITSUHIDE, 240, 71, True))
scene_reveal()

say(NOHIME, "Mitsuhide. Why do you dare to question your master? Have you grown weary of your head?", True)
say(NOHIME, "The only reason you still draw breath after that insolent display is because you have Lord Oda's favor. You'd be wise not to lose it.")
say(PAST_MITSUHIDE, "Does none of this bother you? I thought that unification would finally bring us peace.")
say(NOHIME, "Don't you realize my husband's ambition is so great that neither you, nor anyone else, could stop him?")
say(PAST_MITSUHIDE, "...The lord I served was a man.")
say(NOHIME, "How disappointing. I thought Akechi was a great man, but his head is full of childish ideals.")

scene_close(objs)
sm.warpInstanceIn(MITSUHIDE_DUEL, 0)  # a solo copy: the duel spawns a mob
sm.dispose()
