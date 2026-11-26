# Ellin Forest treetop (867111024), two scenes of video part 4:
# - Tears of a Dragon (59721), scene 2 of 4: the detectives meet Zen and hear about Lingling. Lines as in the GMS
#   playthrough (Jaqdaw, "Stellar Detective 4", 1:31 to 2:20). Continues in 867111022 (flashback).
# - Tiger Trackers (59723) start: the party splits up to search the forest (5:20 to 5:24). The quest stays in progress.
# The map links to 867111025 (no spawn portal of its own), so the player is moved onto the branch, as 867111013 does.
execfile("scripts/quest/_stellar.py")

TEARS_OF_A_DRAGON = 59721
TIGER_TRACKERS = 59723

if sm.hasQuest(TEARS_OF_A_DRAGON):
    openScene()
    sm.teleportInField(-330, 179)
    jett = actor(JETT, -460, 190)
    haku = actor(HAKU, -430, 190)
    kanna = actor(KANNA, -400, 183)
    hayato = actor(HAYATO, -370, 183)
    hero = actor(CHASE, -330, 179)
    zen = actor(ZEN, -85, 150)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(CHASE, "Hey, sorry to bug you, but did you lose something by any chance?", True)
    scene(CHASE, "An animal maybe?")
    scene(ZEN, "How... how did you know?!")
    scene(KANNA, "The pain is written all over your face.")
    scene(CHASE, "We're looking for missing animals, too! A frog with power over the rain named Tutu, and a mystical turtle called Nenne.")
    scene(CHASE, "All the evidence we've gathered suggests they were kidnapped by a group of baddies named PULSAR!")
    scene(CHASE, "We are the Chase Detective Agency, and I'm Detective Chase.")
    scene(CHASE, "These are Agents Swiftblade, White Fan and Ironsight. They're my PARTNERS!")
    scene(HAYATO, "I asked you not to call me that...")
    scene(CHASE, "And this here is my special assistant, Detective #h0#!")
    scene(PLAYER, "Uh...")
    scene(CHASE, "Oh! I forgot to mention. I can understand animals! Isn't that cool?")
    scene(ZEN, "I see. My name is Zen. I'm looking for my friend Lingling.")
    scene(CHASE, "Mr. Zen, please tell us more about it!")
    scene(JETT, "Anything you can tell us might help.")
    scene(ZEN, "Lingling is a tiger. She's my best friend, and she was stolen from me. She never did anything wrong, and IF I EVER FIND WHO TOOK HER, THEY WILL KNOW THE BRUTAL FIST OF JUSTICE.")
    scene(CHASE, "Uh... right. Did Lingling have any special abilities?")
    scene(ZEN, "Special abilities? Lingling is just a lovable tiger. Unless you count loyalty or cuddliness, I don't think she had any special powers.")
    scene(CHASE, "Huh... that's weird.")
    scene(ZEN, "Lingling is the very first friend I made after arriving in this land. I found her wounded in the forest, and nursed her back to health.")
    sm.sendDelay(SCENE_BEAT_MS)
    closeScene([jett, haku, kanna, hayato, hero, zen], 867111022)
elif sm.hasQuest(TIGER_TRACKERS):
    openScene()
    sm.teleportInField(-330, 179)
    jett = actor(JETT, -460, 190)
    kanna = actor(KANNA, -420, 190)
    haku = actor(HAKU, -390, 190)
    hayato = actor(HAYATO, -360, 183)
    zen = actor(ZEN, -335, 179)
    hero = actor(CHASE, -310, 179)
    sm.sendDelay(SCENE_BEAT_MS)
    scene(HAYATO, "Shall we begin by searching for traces of Lingling?", True)
    scene(CHASE, "Okie-dokie! Let's split up and and search the forest!")
    sm.sendDelay(SCENE_BEAT_MS)
    closeScene([jett, kanna, haku, hayato, zen, hero])
else:
    sm.dispose()
