# Ellin Forest (867111022) - Tears of a Dragon (59721), scene 3 of 4: Zen's flashback. He nurses the wounded tiger
# Lingling, then finds her taken by PULSAR. Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 4", 2:39 to
# 4:01). Continues in 867111025. The video's dusk close-up at 3:54 has no text and is left out.
execfile("scripts/quest/_stellar.py")

TEARS_OF_A_DRAGON = 59721
LINGLING = 9400038
LINGLING_CAPTIVE = 9400058
SPACE_PIRATE_COMMANDER = 9400039
SPACE_PIRATE = 9400041

if not sm.hasQuest(TEARS_OF_A_DRAGON):
    sm.dispose()
openScene()
sm.teleportInField(-450, 1888)
sm.blind(True, 255, 0, 0, 0, 0)
zen = actor(ZEN, -560, 1888)
lingling = actor(LINGLING, -420, 1888)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(ZEN, "Hm... That tiger is seriously wounded. If I turn a blind eye, she might not survive.", True)
scene(LINGLING, "Grrr!")
scene(ZEN, "Don't worry. I'm not here to hurt you. I just want to get a look at your wounds.")
scene(LINGLING, "Grr...")
scene(ZEN, "You must be in a lot of pain... I only have a little bit of medicine, but I'll share it with you.")
sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
sm.sendDelay(SCENE_PAUSE_MS)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(ZEN, "Here. You're looking better already!", True)
scene(ZEN, "It's a good thing we met each other, don't you think so?")
scene(ZEN, "You're going to need a name. What do you think about Lingling? It's a good name for a warrior.")
sm.sendDelay(SCENE_BEAT_MS)
sm.sendNpcController(lingling, False)
sm.sendDelay(SCENE_BEAT_MS)
scene(ZEN, "Hey Lingling, I brought dinner. Where are you?", True)
scene(LINGLING, "Grrr... (ROAR)")
scene(ZEN, "Lingling?!")
sm.sendDelay(SCENE_BEAT_MS)
commander = actor(SPACE_PIRATE_COMMANDER, 430, 1722)
captive = actor(LINGLING_CAPTIVE, 470, 1722)
pirate = actor(SPACE_PIRATE, 510, 1722)
sm.sendDelay(SCENE_PAUSE_MS)
scene(ZEN, "No! Stop!", True)
sm.sendDelay(SCENE_PAUSE_MS)
closeScene([zen, commander, captive, pirate], 867111025)
