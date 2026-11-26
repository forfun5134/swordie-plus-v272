# Ellin Forest treetop (867111021), two scenes of video part 4:
# - Tears of a Dragon (59721), scene 1 of 4: Jett's plan, then Kanna spots Zen on a far branch. Lines as in the GMS
#   playthrough (Jaqdaw, "Stellar Detective 4", 1:04 to 1:27). Continues in 867111024.
# - Tiger Trackers (59723) turn-in: the party reads the fur trail and finishes the quest (6:41 to 6:52).
# The map links to 867111025 (no spawn portal of its own), so the player is moved onto the branch, as 867111013 does.
execfile("scripts/quest/_stellar.py")

TEARS_OF_A_DRAGON = 59721
TIGER_TRACKERS = 59723
STRANGE_ANIMAL_FUR = 4034893
CLEAR_EXP = 186400

if sm.hasQuest(TEARS_OF_A_DRAGON):
    openScene()
    sm.teleportInField(-330, 179)
    sm.blind(True, 255, 0, 0, 0, 0)
    jett = actor(JETT, -460, 190)
    haku = actor(HAKU, -430, 190)
    kanna = actor(KANNA, -400, 183)
    hayato = actor(HAYATO, -370, 183)
    hero = actor(CHASE, -330, 179)
    sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
    sm.sendDelay(SCENE_FADE_IN_MS)
    scene(JETT, "Between what we learned from my informant, and all of the evidence we've found here...", True)
    scene(JETT, "Everything points to Ellinia as our next stop. Shall we get a move on?")
    sm.sendDelay(SCENE_BEAT_MS)
    zen = actor(ZEN, -85, 150)
    scene(JETT, "Good, you're here. We should start looking for leads.", True)
    scene(HAYATO, "Who? Where?")
    scene(KANNA, "Him, over there. He looks lost and sad, don't you think?")
    sm.sendDelay(SCENE_BEAT_MS)
    closeScene([jett, haku, kanna, hayato, hero, zen], 867111024)
elif sm.hasQuest(TIGER_TRACKERS) and sm.hasItem(STRANGE_ANIMAL_FUR, 5):
    openScene()
    sm.teleportInField(-330, 179)
    jett = actor(JETT, -460, 190)
    kanna = actor(KANNA, -420, 190)
    haku = actor(HAKU, -390, 190)
    hayato = actor(HAYATO, -360, 183)
    zen = actor(ZEN, -335, 179)
    hero = actor(CHASE, -310, 179)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(JETT, "There's more fur the deeper in we get, just like Zen said.", True)
    scene(KANNA, "There's a clear trail here.")
    scene(CHASE, "PULSAR might be at the end of it!")
    sm.sendDelay(SCENE_BEAT_MS)
    sm.consumeItem(STRANGE_ANIMAL_FUR, sm.getQuantityOfItem(STRANGE_ANIMAL_FUR))
    sm.completeQuestNoCheck(TIGER_TRACKERS)
    sm.setQuestEx(CASE_PROGRESS, str(TIGER_TRACKERS - 59699), "1")
    sm.showClearStageExpWindow(CLEAR_EXP)
    closeScene([jett, kanna, haku, hayato, zen, hero])
else:
    sm.dispose()
