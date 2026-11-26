# Ellin Forest, PULSAR's hideout (867111029) - A Totally Ordinary Cave (59726), scene 2 of 2: past the cave the party
# stands before PULSAR's cloaked spaceship. Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 4", 11:21 to
# 11:43). Clears the quest.
execfile("scripts/quest/_stellar.py")

TOTALLY_ORDINARY_CAVE = 59726
CLEAR_EXP = 186400

if not sm.hasQuest(TOTALLY_ORDINARY_CAVE):
    sm.dispose()
openScene()
sm.teleportInField(-300, 328)
sm.blind(True, 255, 0, 0, 0, 0)
zen = actor(ZEN, -480, 328)
kanna = actor(KANNA, -420, 328)
haku = actor(HAKU, -380, 328)
hayato = actor(HAYATO, -340, 328)
hero = actor(CHASE, -280, 328)
jett = actor(JETT, -200, 328)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(CHASE, "Is this it? PULSAR's secret lair?!", True)
scene(JETT, "This is PULSAR's spaceship. It's been cloaked to blend in with the forest.")
scene(JETT, "They must be planning to take the stolen animals back into space.")
scene(CHASE, "They've been keeping Toots and the others on a spaceship? We would never have been able to find them if they went into outerspace!")
scene(ZEN, "Come. It is time to save our friends.")
scene(KANNA, "It's faint but I can sense Nenne's aura inside. Let's hurry!")
sm.sendDelay(SCENE_BEAT_MS)
sm.completeQuestNoCheck(TOTALLY_ORDINARY_CAVE)
sm.setQuestEx(CASE_PROGRESS, str(TOTALLY_ORDINARY_CAVE - 59699), "1")
sm.showClearStageExpWindow(CLEAR_EXP)
closeScene([zen, kanna, haku, hayato, hero, jett])
