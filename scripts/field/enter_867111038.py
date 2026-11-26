# ISS Pillager look-alike (Kobold cave floor, flat at y 305), three scenes of video part 7, told apart by the quest:
# - PULSAR's Puppetmaster (59736): the party before the captive animals' tubes (part 7, 0:43 to 1:19).
# - Walk the Plank (59738): the pirates are interrogated and handed to the Galactic Authority (1:53 to 3:43).
# - The Bounty of Friendship (59739): Jett splits the bounty (3:55 to 4:25).
# The map has no usable spawn point, so the player is moved onto the floor (as 867111013 does). The video's tubes, saucer
# and the pirate line-up are scenery of GMS' map that this map lacks; the actors stand on the floor.
execfile("scripts/quest/_stellar.py")

GROUND_Y = 126
HERO_X = 730
SPACE_PIRATE = 9400041
KELM = 9400051
ABBES = 9400052
CLEAR_EXP = 191500


def party():
    sm.teleportInField(HERO_X, GROUND_Y)
    zen = actor(ZEN, 530, GROUND_Y)
    hayato = actor(HAYATO, 590, GROUND_Y)
    kanna = actor(KANNA, 650, GROUND_Y)
    haku = actor(HAKU, 690, GROUND_Y)
    jett = actor(JETT, 810, GROUND_Y)
    hero = actor(CHASE, HERO_X, GROUND_Y)
    return [zen, hayato, kanna, haku, jett, hero]


def clear(questId):
    sm.completeQuestNoCheck(questId)
    sm.setQuestEx(CASE_PROGRESS, str(questId - 59699), "1")
    sm.showClearStageExpWindow(CLEAR_EXP)


if sm.hasQuest(59736):
    openScene()
    actors = party()
    sm.sendDelay(SCENE_BEAT_MS)
    scene(ZEN, "There are still more animals to save. OUR WORK IS NOT DONE.", True)
    scene(CHASE, "How could PULSAR be so cruel?")
    scene(KANNA, "What about the other animals?")
    scene(JETT, "We should take these ones to safety first. We'll come back for the others.")
    scene(HAYATO, "A sound plan. Let us deliver our friends to safety.")
    sm.sendDelay(SCENE_BEAT_MS)
    clear(59736)
    closeScene(actors)
elif sm.hasQuest(59738):
    openScene()
    actors = party()
    pirates = [actor(SPACE_PIRATE, x, GROUND_Y) for x in (950, 1000, 1050, 1100)]
    actors = actors + pirates
    sm.sendDelay(SCENE_BEAT_MS)
    scene(HAYATO, "Good, you've arrived", True)
    scene(CHASE, "Am I the last one here?")
    scene(KANNA, "Jett is interrogating the remnants of PULSAR about their leader before she hands them over to the Galactic Authority.")
    scene(JETT, "If you cooperate with us now, the Galactic Authority may be lenient when they determine your sentence.")
    scene(SPACE_PIRATE, "Hmph! I ain't no rat, lady! I won't betray the cap'n.")
    scene(JETT, "Well... You've left me no choice. We'll have to take a more... uncomfortable approach.")
    scene(SPACE_PIRATE, "Eek!  Ah. Ow! Hee hee. Stop! That tickles! Hahaha. Waaah.")
    scene(JETT, "That's the first smart decision you've made all day.")
    scene(SPACE_PIRATE, "To be honest... I ain't never met the big bosses. Swear on me mum's grave! I was just followin' orders.")
    scene(SPACE_PIRATE, "We been flittin' about the galaxy, lookin' for animals what have lots of mana, see?")
    scene(SPACE_PIRATE, "We used the fancy lab tech for drainin' their mana to grow clones...")
    scene(JETT, "What were you going to use the clones for?")
    scene(SPACE_PIRATE, "Me boss... He... he wants to build an army.")
    scene(JETT, "Who is this 'boss,' and why is he creating an army?!")
    scene(SPACE_PIRATE, "That's all they told me, I swear! They said 'snatch up animals what have lots of mana, and bring 'em to base...'")
    scene(SPACE_PIRATE, "I'm telling the gods-honest truth. Small fries like me, we do the job n' we get paid. We don't be askin' no questions...")
    scene(PLAYER, "(An army... looks like this is going to be tougher than we thought...)")
    scene(JETT, "Hmm. I guess we'll just have to take down PULSAR's leadership. As for you, you're going to space-jail.")
    scene(SPACE_PIRATE, "I. I'm gettin' a reduced sentence, right? I co-operated n' everyfin'!")
    scene(JETT, "You'll get the sentence you deserve.")
    scene(JETT, "Here are your pirates. Be on your guard, they're a sneaky bunch.")
    kelm = actor(KELM, 1200, GROUND_Y)
    abbes = actor(ABBES, 1260, GROUND_Y)
    actors = actors + [kelm, abbes]
    scene(KELM, "Captain, is this everyone?")
    scene(ABBES, "This can't be all of PULSAR.")
    scene(JETT, "Some of the pirates fled when we began our assault.")
    scene(JETT, "Don't worry. I'll track them down. It's what I do.")
    scene(JETT, "Is this the full bounty for PULSAR? I can't take this. Just give me a portion.")
    scene(JETT, "PULSAR's remnants are still out there")
    sm.sendDelay(SCENE_BEAT_MS)
    clear(59738)
    closeScene(actors)
elif sm.hasQuest(59739):
    openScene()
    actors = party()
    sm.sendDelay(SCENE_BEAT_MS)
    scene(HAYATO, "Leaving without saying farewell?", True)
    scene(JETT, "We're not done yet. Besides... I'm no good at goodbyes.")
    scene(CHASE, "That's right! The Stellar Detectives can't disband until their work is done!")
    scene(KANNA, "Today was just a small taste OF THE RETRIBUTION THAT AWAITS PULSAR!")
    scene(JETT, "Here... I know I said I wanted all of it. But I'd like to split the bounty with all of you, as thanks.")
    scene(KANNA, "I'm not one to turn down free space-money.")
    scene(CHASE, "Ooooh! Chase is going to go shopping for new detective clothes!")
    sm.sendDelay(SCENE_BEAT_MS)
    clear(59739)
    closeScene(actors)
else:
    stranded()
