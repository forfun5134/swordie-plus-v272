# PULSAR's ship, tube room (867111035), two scenes after a boss fight:
# - Alive and Croaking (59730): the jewel is broken and Tutu lies unconscious. Lines as on GMS. The jewel close-up has
#   no text and is left out. Clears the quest.
# - Slow and Steady (59733): the same for Nenne, then Eka drops in and learns of Lingling. Lines as on GMS. Clears the
#   quest.
# The map has no usable spawn point, so the player is moved onto the floor.
execfile("scripts/quest/_stellar.py")
execfile("scripts/quest/_stellar_scene_p5.py")

ALIVE_AND_CROAKING = 59730
SLOW_AND_STEADY = 59733
CLEAR_EXP = 186400
EKA = 9400065



def clearStage(questId):
    sm.completeQuestNoCheck(questId)
    sm.setQuestEx(CASE_PROGRESS, str(questId - 59699), "1")
    sm.showClearStageExpWindow(CLEAR_EXP)


if sm.hasQuest(ALIVE_AND_CROAKING):
    openScene()
    actors = partyActors()
    tutu = actor(TUTU, 900, GROUND_Y)
    actors.append(tutu)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(CHASE, "Tutu! Come back to me Toots!", True)
    scene(KANNA, "I think he's still alive... He's just unconscious.")
    scene(CHASE, "(Sobs) I'm sorry Tutu... if only I found you sooner...")
    scene(CHASE, "Toots says he's grateful we came to help him.")
    scene(HAYATO, "It is too early for thanks. We still need to defeat PULSAR.")
    scene(ZEN, "That's right. Let's go and find Lingling and Nenne.")
    sm.sendDelay(SCENE_BEAT_MS)
    clearStage(ALIVE_AND_CROAKING)
    closeScene(actors)
elif sm.hasQuest(SLOW_AND_STEADY):
    openScene()
    actors = partyActors()
    nenne = actor(NENNE, 900, GROUND_Y)
    eka = actor(EKA, 760, GROUND_Y)
    actors.append(nenne)
    actors.append(eka)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(HAYATO, "Nenne! It's me Hayato. Don't you recognize me?", True)
    scene(NENNE, ". . . Krr. . .")
    scene(EKA, "Ugh. The air conditioning is broken in the Critter Champs clubhouse. Oh hey, what's going on out here?")
    scene(NENNE, "Krrrr krr. Krrrr!")
    scene(EKA, "Huh? What's a Lingling, and why do you want ME to save it?")
    scene(ZEN, "He knows Lingling!?")
    scene(HAYATO, "Lingling must be here too. Let's go find her!")
    scene(ZEN, "(Sobs) Lingling! I'll save you IF IT'S THE LAST THING I DO.")
    sm.sendDelay(SCENE_BEAT_MS)
    clearStage(SLOW_AND_STEADY)
    closeScene(actors)
else:
    stranded()
sm.dispose()
