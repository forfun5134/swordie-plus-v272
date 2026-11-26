# Ellin Forest cave mouth (867111027) - A Totally Ordinary Cave (59726), scene 1 of 2: the party reaches the entrance
# of PULSAR's hideout and Kanna senses what is inside. Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 4",
# 10:44 to 11:18). Continues in 867111029.
execfile("scripts/quest/_stellar.py")

TOTALLY_ORDINARY_CAVE = 59726

if not sm.hasQuest(TOTALLY_ORDINARY_CAVE):
    sm.dispose()
openScene()
sm.teleportInField(-700, 2157)
sm.blind(True, 255, 0, 0, 0, 0)
zen = actor(ZEN, -860, 2162)
hero = actor(CHASE, -700, 2157)
hayato = actor(HAYATO, -620, 2160)
kanna = actor(KANNA, -540, 2155)
haku = actor(HAKU, -500, 2153)
jett = actor(JETT, -430, 2152)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(ZEN, "This looks to be the entrance of their hideout. Lingling, I AM HERE TO SAVE YOU.", True)
scene(KANNA, "Wait! I sense a powerful energy within.")
scene(KANNA, "Anger... sadness... hatred... Be ready, everyone.")
scene(KANNA, "It'd be dangerous to just rush in. We should take our time and look around.")
sm.sendDelay(SCENE_BEAT_MS)
closeScene([zen, hero, hayato, kanna, haku, jett], 867111029)
