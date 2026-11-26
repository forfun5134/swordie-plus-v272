# Momijigaoka camp (867111010) - A Slow-Speed Chase (59711), scene 3 of 4: Hayato's memory of Nenne following him.
# Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 2", 3:05 to 3:34).
execfile("scripts/quest/_stellar.py")

SLOW_SPEED_CHASE = 59711
GATE_SCENE = 867111011

if not sm.hasQuest(SLOW_SPEED_CHASE):
    sm.dispose()
openScene()
sm.blind(True, 255, 0, 0, 0, 0)
hayato = actor(HAYATO, 396, 28)
nenne = actor(NENNE, 560, 28)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(HAYATO, "Stop following me.", True)
scene(NENNE, "...")
scene(HAYATO, "What do you want? Do you not have... turtle-things to be doing?")
scene(NENNE, "...")
scene(HAYATO, "If you insist on tagging along, at least do me the courtesy of moving quickly.")
sm.sendDelay(SCENE_BEAT_MS)
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
closeScene([hayato, nenne], GATE_SCENE)
