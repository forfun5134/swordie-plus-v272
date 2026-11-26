# ISS Pillager look-alike (Kobold cave floor, flat at y 305), two scenes of video part 7, told apart by the quest:
# - The Galaxy's Finest (59740): the party goes on, Chase's theme song (part 7, 4:38 to 5:26; frames resume at 6:51).
# - A Conspiracy, Continued (59741): the Space Pirate Commander wipes the detectives' memories (7:03 to 8:46).
# Simplified: the video shows no fight against the Commander (he wipes their minds with a device), so there is none.
# The map has no usable spawn point, so the player is moved onto the floor (as 867111013 does).
execfile("scripts/quest/_stellar.py")

GROUND_Y = 126
HERO_X = 780
COMMANDER = 9400039
CLEAR_EXP = 191500


def party():
    sm.teleportInField(HERO_X, GROUND_Y)
    zen = actor(ZEN, 580, GROUND_Y)
    hayato = actor(HAYATO, 640, GROUND_Y)
    kanna = actor(KANNA, 700, GROUND_Y)
    haku = actor(HAKU, 740, GROUND_Y)
    jett = actor(JETT, 860, GROUND_Y)
    hero = actor(CHASE, HERO_X, GROUND_Y)
    return [zen, hayato, kanna, haku, jett, hero]


def clear(questId):
    sm.completeQuestNoCheck(questId)
    sm.setQuestEx(CASE_PROGRESS, str(questId - 59699), "1")
    sm.showClearStageExpWindow(CLEAR_EXP)


if sm.hasQuest(59740):
    openScene()
    actors = party()
    sm.sendDelay(SCENE_BEAT_MS)
    scene(JETT, "Well, what are you all going to do now?", True)
    scene(JETT, "I'm not going to stop until PULSAR is gone. Their ship is still making clones.")
    scene(ZEN, "You're not going without me. I won't let what happened to Lingling happen to anyone else.")
    scene(HAYATO, "I must inform the princess of what has happened.")
    scene(KANNA, "Well I'm going to stop PULSAR with them!")
    scene(HAYATO, "You would have me go alone?")
    scene(KANNA, "I'm just being considerate. I figured the first thing you'd want to do when you get back is play with Nenne.")
    scene(HAYATO, "D-don't be silly. I'm not a child!")
    scene(CHASE, "Detective Chase may have closed the case of the missing animals, but she's not going home until she catches all the baddies!")
    scene(JETT, "Then it's settled. Let's go finish PULSAR!")
    scene(CHASE, "Wait... wait a minute please!")
    scene(CHASE, "On this momentous occasion, I think it's important to celebrate our successes...")
    scene(CHASE, "Aren't we the heroes who struggled against all odds to put a stop to the evil PULSAR?")
    scene(CHASE, "I think it would be wrong to leave without taking a moment to reflect on our triumph... WITH THE STELLAR DETECTIVE THEEEEME SOOOONG!")
    scene(ZEN, "I DO NOT KNOW WHY WE ARE SHOUTING BUT I AM EXCITED.")
    scene(JETT, "Chase... maybe now isn't the best time for that.")
    scene(HAYATO, "I... need to be somewhere else.")
    scene(CHASE, "It's a short song, and the lyrics are easy to remember. Do you know how haaaaard it was to compose a theme song while stopping evil space pirates?")
    scene(CHASE, "Oooooooh they're the greatest gumshoes in the Maple-y galaxy--")
    # TODO unread line at 5:26 to 6:51: the video has no frames there (the rest of the song)
    sm.sendDelay(SCENE_BEAT_MS)
    clear(59740)
    closeScene(actors)
elif sm.hasQuest(59741):
    openScene()
    actors = party()
    sm.sendDelay(SCENE_BEAT_MS)
    scene(ZEN, "Are you ready to take down PULSAR once and for all?", True)
    commander = actor(COMMANDER, 450, GROUND_Y)
    actors.append(commander)
    scene(COMMANDER, "Hmph. So so you've returned, have you?")
    scene(CHASE, "Who goes there! Show yourself, or face detective justice!")
    scene(COMMANDER, "You may have caught my men and foiled my plans, but PULSAR has fought greater foes than you lot and escaped unscathed!")
    scene(ZEN, "You've done a lot of running then? Hah!")
    scene(JETT, "Nice job Zen!")
    scene(CHASE, "Ah! He really nailed the scary villain look!")
    scene(HAYATO, "What's the matter, Zen?")
    scene(ZEN, "THE MIGHTY DRAGON DOES NOT FORGIVE. THE DRAGON DOES NOT FORGET...")
    scene(ZEN, "Because of you... Lingling... THIS SHIP WILL BE YOUR GRAVE.")
    scene(COMMANDER, "Ah. A good old fashioned vendetta! Sorry, boy, but I don't have time for a nemesis at the moment.")
    scene(COMMANDER, "No, I'm afraid your meddling ends here.")
    scene(CHASE, "Hah! You sure talk big! Don't you know PULSAR is over?")
    scene(COMMANDER, "Never trust a pirate to be unprepared. Well, never trust them for anything, I suppose.")
    scene(COMMANDER, "'His' army will continue to grow, and as for you lot... Nighty-night.")
    scene(COMMANDER, "It'd be best if you forget aaaaall about us and go back to where you came from.")
    sm.blind(True, 255, 255, 255, 255, 300)
    sm.sendDelay(600)
    sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
    scene(CHASE, "Ugh... No... Can't.. Forget...")
    scene(COMMANDER, "Hahaha! You see? PULSAR can't be beat by some meddling runts.")
    scene(PLAYER, "...! So that's what happened. That's why I couldn't remember anything about PULSAR.")
    scene(PLAYER, "Now I remember everything! I still have to stop PULSAR!")
    scene(PLAYER, "I've got to return to PULSAR's secret hideout right now! I have to stop them from building their clone army.")
    sm.sendDelay(SCENE_BEAT_MS)
    clear(59741)
    closeScene(actors)
else:
    stranded()
