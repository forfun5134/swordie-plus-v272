# Momijigaoka camp (867111009) - A Slow-Speed Chase (59711), scene 2 of 4: Yamanaka Yukimori reports Nenne gone.
# Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 2", 2:35 to 2:53).
execfile("scripts/quest/_stellar.py")

SLOW_SPEED_CHASE = 59711
FLASHBACK_SCENE = 867111010

if not sm.hasQuest(SLOW_SPEED_CHASE):
    sm.dispose()
openScene()
hayato = actor(HAYATO, -338, 23)
kanna = actor(KANNA, -450, 23)
haku = actor(HAKU, -500, 23)
yukimori = actor(YUKIMORI, -150, 23)
sm.sendDelay(SCENE_BEAT_MS)
scene(YUKIMORI, "You're finally here! Something terrible has happened! Nenne is... He's...!", True)
scene(HAYATO, "Huh? Do you know where he is? Speak up!")
scene(YUKIMORI, "I looked away for one second, and he was gone. I'm so ashamed. Please forgive me!")
scene(KANNA, "There's no need for you to apologize. It was Hayato's job to look after Nenne.")
scene(HAYATO, "What? I didn't agree to that! I have better things to do than look after some turtle.")
scene(KANNA, "Oh really?")
sm.sendDelay(SCENE_BEAT_MS)
# the memory of the day Hayato was given Nenne, over a black screen
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_FADE_MS)
scene(HAYATO, "But, your highness... why me? Surely there are better uses of my time.", True)
sm.sendDelay(SCENE_BEAT_MS)
closeScene([hayato, kanna, haku, yukimori], FLASHBACK_SCENE)
