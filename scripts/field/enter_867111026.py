# Ellin Forest log walkways (867111026) - A Star is Born (59724): the party follows Lingling's fur down the walkways,
# Zen gets a code name and Chase names the team. Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 4",
# 7:06 to 9:46). The walkways zigzag down in levels; the party is placed on the top one and is moved down a level
# at the video's two "walks on" cuts (8:03 and 8:30).
execfile("scripts/quest/_stellar.py")

A_STAR_IS_BORN = 59724
CLEAR_EXP = 186400
LEVEL_ONE = 1268
LEVEL_TWO = 1628
LEVEL_THREE = 1988


def placeParty(y):
    """Spawns the party on the walkway at height y and moves the (hidden) player there so the camera follows."""
    sm.teleportInField(-330, y)
    return [actor(JETT, -440, y), actor(HAKU, -400, y), actor(KANNA, -370, y), actor(HAYATO, -340, y),
            actor(ZEN, -300, y), actor(CHASE, -250, y)]


def walkDown(party, y):
    sm.blind(True, 255, 0, 0, 0, SCENE_FADE_MS)
    sm.sendDelay(SCENE_FADE_MS)
    for obj in party:
        sm.sendNpcController(obj, False)
    nextParty = placeParty(y)
    sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
    sm.sendDelay(SCENE_FADE_IN_MS)
    return nextParty


if not sm.hasQuest(A_STAR_IS_BORN):
    sm.dispose()
openScene()
sm.blind(True, 255, 0, 0, 0, 0)
party = placeParty(LEVEL_ONE)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(JETT, "Let's keep following the fur!", True)
scene(ZEN, "Hey guys, so I was thinking... Do I get a cool code name too? What about... Agent Dragonfury?")
scene(CHASE, "I. LOVE. IT.")
scene(HAYATO, "???")
scene(CHASE, "So... I know we didn't all meet under the best circumstances, but I'm glad we did!")
scene(CHASE, "And look at us now, the bestest detective team Maple World's ever seen!")
scene(ZEN, "Thank you all for helping me search for Lingling. I know that when we confront our foe together WE WILL CRUSH THEM BENEATH THE HEEL OF RETRIBUTION.")
scene(JETT, "Uh... In the mean time, let's focus on finding PULSAR's hideout.")
scene(CHASE, "I knooooow! While we're looking, why don't we sing a song?")
scene(CHASE, "Ohhh, It's a Maple-Life for me! No...? Maybe something else...")
scene(CHASE, "How about a game of Spy? Ooor, we could tell spooky stories!")
scene(CHASE, "Agent Ironsight, you go first!")
scene(JETT, "Forget it. Let's go. Bounties don't stand still, waiting to be captured.")
party = walkDown(party, LEVEL_TWO)
scene(CHASE, "Wait! First we need a super cool name for our all-star detective team!", True)
scene(CHASE, "Umm... How about.. Maple Detectives? Since we're a gathering of detectives representing Maple World! How does that sound?")
scene(HAYATO, "Why not call ourselves the 'Blades of Truth?' Ah... forget I said anything. We should set off.")
scene(CHASE, "'Blades of Truth...?' It does sound cool, but does it really say 'Detective?' Hmm.")
party = walkDown(party, LEVEL_THREE)
scene(KANNA, "Is that really the best we can do? If we're going against PULSAR, there's got to be something a little more relevant.", True)
scene(HAYATO, "Hmph. I don't see you offering any better suggestions, Kanna.")
scene(CHASE, "OooOoh! That's it, Agent White Fan! I have an idea.")
scene(CHASE, "Agent Ironsight, does PULSAR stand for anything?")
scene(JETT, "It's the pirate codes of conduct. 'Pillage, Unnerve, Loot, Shoot, Argue, Repeat.' It's not like they could really forget them.")
scene(CHASE, "Baddies from space? Hmmm. Why don't we call ourselves the Stellar Detectives!")
scene(JETT, "Stellar Detectives?")
scene(CHASE, "You know because, space! And because we're all awesome!")
scene(CHASE, "I think it's got pizazz! The Stellar Detectives, chasing down PULSAR wherever they may hide!")
scene(JETT, "Do we really need a name? I'll be happy as long as I catch my bounty.")
scene(ZEN, "Does it need to be so flashy?")
scene(JETT, "I could go either way.")
scene(KANNA, "It is... clever... but I prefer simplicity and efficiency.")
scene(HAYATO, "I actually quite like it.")
scene(CHASE, "Then it's settled! I'll start composing our theme song. Doot-doot-doo... DETECTIVES!")
scene(HAYATO, "...")
sm.sendDelay(SCENE_BEAT_MS)
sm.completeQuestNoCheck(A_STAR_IS_BORN)
sm.setQuestEx(CASE_PROGRESS, str(A_STAR_IS_BORN - 59699), "1")
sm.showClearStageExpWindow(CLEAR_EXP)
closeScene(party)
