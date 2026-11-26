# Momijigaoka (867111008) - A Slow-Speed Chase (59711), scene 1 of 4: Kanna finds Hayato. Lines as in the GMS
# playthrough (Jaqdaw, "Stellar Detective 2", 2:13 to 2:28).
execfile("scripts/quest/_stellar.py")

SLOW_SPEED_CHASE = 59711
CAMP_SCENE = 867111009

if not sm.hasQuest(SLOW_SPEED_CHASE):
    sm.dispose()
openScene()
hayato = actor(HAYATO, -215, 24)
kanna = actor(KANNA, 60, 24)
haku = actor(HAKU, 100, 24)
sm.sendDelay(SCENE_BEAT_MS)
scene(HAYATO, "Kanna? What brings you here in such a hurry?", True)
scene(KANNA, "Nenne is missing! I came as soon as I heard.")
scene(KANNA, "But what are you doing here?")
scene(HAYATO, "I... thought it was about time I stopped by.")
scene(KANNA, "Yeah right. You never come here without a reason.")
scene(HAYATO, "Come, let us search for Nenne.")
sm.sendDelay(SCENE_BEAT_MS)
closeScene([hayato, kanna, haku], CAMP_SCENE)
