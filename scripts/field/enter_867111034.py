# PULSAR's ship, tube room (867111034), two boss fights of video part 5:
# - Fending off the Frogpocalypse (59729): berserk Tutu (Alpha Tutu). The video shows no dialogue for it, so the map
#   goes straight to the fight; the chat line is the one the video shows ("Tutu is going berserk. Defeat him
#   immediately!", "Stellar Detective 4" 19:59). Simplified: the timer and the warning banner are left out.
# - Little Mutant Monster Turtles (59732): the party finds Nenne in his tube and he goes berserk (Alpha Nenne). Lines as
#   in the GMS playthrough (Jaqdaw, "Stellar Detective 5", 3:32 to 3:55). Simplified: no timer, no fire-breath warnings.
# The map has no usable spawn point, so the player is moved onto the floor. Dying in a fight leaves the quest in
# progress.
execfile("scripts/quest/_stellar.py")
execfile("scripts/quest/_stellar_scene_p5.py")

FROGPOCALYPSE = 59729
MUTANT_TURTLES = 59732
ALPHA_TUTU = 9410857
ALPHA_NENNE = 9410852

if sm.hasQuest(FROGPOCALYPSE):
    sm.teleportInField(HERO_X, GROUND_Y)
    sm.systemMessage("Tutu is going berserk. Defeat him immediately!")
    fight([ALPHA_TUTU], [(ALPHA_TUTU, 1000)])
    completeQuiet(FROGPOCALYPSE)
    leaveMap()
elif sm.hasQuest(MUTANT_TURTLES):
    openScene()
    actors = partyActors()
    nenne = actor(NENNE, 900, GROUND_Y)
    actors.append(nenne)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(HAYATO, "Nenne! We have come to rescue you!", True)
    scene(HAYATO, "What kind of monsters would do this to Nenne?")
    scene(ZEN, "We must destroy the jewel immediately!")
    scene(JETT, "We've come this far, there's no turning back!")
    scene(CHASE, "Uh oh..")
    sm.sendDelay(SCENE_BEAT_MS)
    endScene(actors)
    sm.systemMessage("Nenne is going berserk. Defeat him immediately!")
    fight([ALPHA_NENNE], [(ALPHA_NENNE, 1000)])
    completeQuiet(MUTANT_TURTLES)
    leaveMap()
else:
    stranded()
sm.dispose()
