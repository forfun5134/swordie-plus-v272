# PULSAR's ship, tube room (867111033), two scenes of video part 5, each ending in a fight on this same map:
# - It's Raining Frogs (59728): the party finds Tutu in his capsule, the jewel flashes, then Tutu clones swarm. Lines as
#   in the GMS playthrough (Jaqdaw, "Stellar Detective 4", 12:37 to 14:59). The video's cube-corridor walk (13:16 to
#   14:02, gameplay) is left out. Simplified: the timed instance with traps becomes 5 Tutu Clones on a flat floor.
# - Too Many Turtles (59731): the party finds the Nenne clones in their tubes, then fights through them. Lines as in the
#   GMS playthrough (Jaqdaw, "Stellar Detective 5", 2:01 to 2:14). Simplified: the traps and the timer are left out and
#   the clones are 3 Nenne Clones and 2 Grouchy Nenne Clones.
# The map has no usable spawn point, so the player is moved onto the floor (as 867111013 does). Dying in a fight
# leaves the quest in progress.
execfile("scripts/quest/_stellar.py")
execfile("scripts/quest/_stellar_scene_p5.py")

RAINING_FROGS = 59728
TOO_MANY_TURTLES = 59731
TUTU_CLONE = 9410856
NENNE_CLONE = 9410850
GROUCHY_NENNE_CLONE = 9410851
CLONE_SPAWNS = [900, 1050, 1200, 1350, 1500]

if sm.hasQuest(RAINING_FROGS):
    openScene()
    actors = partyActors()
    tutu = actor(TUTU, 900, GROUND_Y)
    actors.append(tutu)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(JETT, "Remember, PULSAR is an interstellar crime organization. There could be any number of unusual traps waiting throughout the ship. Stay alert.", True)
    scene(ZEN, "TRAPS WILL NOT STOP ME. I will not rest until Lingling is free.")
    scene(HAYATO, "...Why have you stopped?")
    scene(JETT, "There's no need to be scared, Chase. It's not like these traps are going to melt your face off or anything... Probably not, anyway.")
    scene(CHASE, "I'm not s-s-scared! Let's go!")
    scene(KANNA, "That Chase seems a little stranger every day.")
    scene(CHASE, "TUTU! (Sniffs) What are they doing to you?")
    scene(CHASE, "Tutu! Tutu! It's me, Chase. Can you hear me? Please, snap out of it!")
    scene(TUTU, "...")
    scene(CHASE, "Tutu! Don't you remember your old pal Chase? Please... Say something!")
    scene(TUTU, "GRAWR! Ribbit. RIBARGH!")
    scene(JETT, "Chase, do you see that weird jewel? It flashed right before Tutu was transformed.")
    scene(KANNA, "It seems like that jewel is absorbing Tutu's mana and affecting his mind.")
    scene(KANNA, "Tutu's mana is draining rapidly, we have to do something.")
    scene(ZEN, "Then that is what we must do. Let's return Tutu to normal!")
    scene(PLAYER, "Chase... we may have to hurt Tutu. He's your friend, you have to make the decision.")
    scene(CHASE, "If it will bring back the Toots I know and love, I'll do it!")
    sm.sendDelay(SCENE_BEAT_MS)
    endScene(actors)
    sm.systemMessage("It's turned explosive! Don't touch the TuTu Egg.")
    fight([TUTU_CLONE], [(TUTU_CLONE, x) for x in CLONE_SPAWNS])
    completeQuiet(RAINING_FROGS)
    leaveMap()
elif sm.hasQuest(TOO_MANY_TURTLES):
    openScene()
    actors = partyActors()
    sm.sendDelay(SCENE_BEAT_MS)
    scene(JETT, "Look, turtle clones! Nenne must be here, don't you think?", True)
    scene(HAYATO, "There's no mistaking it, that's Nenne.")
    scene(HAYATO, "He looks like a mindless robot, just like Tutu...")
    scene(KANNA, "They're experimenting on him the same way they did with Tutu.")
    scene(JETT, "That's right. Let's fight our way through and save him!")
    sm.sendDelay(SCENE_BEAT_MS)
    endScene(actors)
    sm.systemMessage("Make it past the traps and find Nenne!")
    spawns = [(NENNE_CLONE, 900), (NENNE_CLONE, 1050), (NENNE_CLONE, 1200),
              (GROUCHY_NENNE_CLONE, 1350), (GROUCHY_NENNE_CLONE, 1500)]
    fight([NENNE_CLONE, GROUCHY_NENNE_CLONE], spawns)
    completeQuiet(TOO_MANY_TURTLES)
    leaveMap()
else:
    stranded()
sm.dispose()
