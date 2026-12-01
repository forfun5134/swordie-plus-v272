# Kenneth's House (871000014): the visit of [Home] A Brand New Home (64605), reached from the square's goKenneth portal.
# From GMS 272.3 packet captures (2026-11-21, recording-03 and a second run for the other promise answer): the camera,
# the title, the dims, the walks and flips, Kenneth's entrance and drawing, the blueprint picture, the tip picture, the
# Cozy Mushroom House Blueprint (2630598), the quest's record (give, dir) and every line with its #face#. GMS hands
# the quest in, opens Build in the Home menu and puts you in Kenneth's House (871000001).
from net.swordie.ms.client.character.home import Home
ALVIN = 9400921
AMY = 9400920
KENNETH = 9400922
AMY_ACTOR = 9400928
ALVIN_ACTOR = 9400929
KENNETH_ACTOR = 9400931
BRAND_NEW_HOME = 64605
BLUEPRINT = 2630598
KENNETHS_HOUSE = 871000001

# Dialogue exactly as GMS sends it: NPC lines are box chat with param 0x25 and the portrait NPC as the inner speaker,
# the player's lines param 0x39. The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)

def alvin(text):
    return npc_line(ALVIN, text)

def amy(text):
    return npc_line(AMY, text)

def kenneth(text):
    return npc_line(KENNETH, text)

def spawn(npc, x, y, flip):
    object_id = sm.spawnNpcGetObjectId(npc, x, y, flip)
    sm.showNpcSpecialActionByTemplateId(npc, "summon")
    return object_id

if not sm.hasQuest(BRAND_NEW_HOME):
    sm.warp(KENNETHS_HOUSE, 1)
elif not sm.canHold(BLUEPRINT, 1):
    sm.chat("Make room in your Use inventory first.")
    sm.warp(KENNETHS_HOUSE, 1)
else:
    sm.enterNativeCameraDirectionMode()
    sm.removeAdditionalEffect()
    spawn(AMY_ACTOR, -200, 250, True)
    spawn(ALVIN_ACTOR, -300, 250, True)
    sm.blind(1, 255, 0, 0)
    sm.cameraSwitch(17, 0, 1000, 2000, -150, 80)
    sm.createFieldTextEffect("#fs20#Architect Kenneth's Home", 50, 2000, 6, -50, -50, 1, 4, 0, 0, 0)
    sm.sendDelay(1000)
    sm.cameraSwitch(13, 3000, 350, 0)
    sm.sendDelay(600)
    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1000)
    me("#bWhoa...")
    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)
    sm.cameraSwitch(12, 0, 250, 300)
    sm.cameraSwitch(13, 3000, -350, 0)
    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1000)
    sm.forcedMove(False, 180)
    sm.sendDelay(1000)
    sm.forcedFlip(True)
    me("#bWow! What is this? A Zakum... table?! ")
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 20, 100)
    amy("#face0#Oh, how'd you know that?")
    me("#bWell, it looks like Zakum's Rock Fist. ")
    sm.moveNpcByTemplateId(ALVIN_ACTOR, False, 80, 100)
    alvin("#face0#I see... We've never seen Zakum ourselves, so we don't really know what he looks like. ")
    alvin("#face1#Supposedly, Kenneth got this table back in his old Explorer days, when he fought Zakum. ")
    amy("#face0#That's the way I heard it. Over and over. ")
    me("#bHe fought Zakum and got a table? ")
    alvin("#face1#The boss monsters of Maple World have all kinds of treasures... including special furnishings, "
          "apparently. ")
    kenneth_object = spawn(KENNETH_ACTOR, 270, 260, False)
    alvin("#face0#I've heard that's how you can get the #t2672045:#, the #t2672046:#, the #t2672013:#... Do you know "
          "any others, Amy? ")
    amy("#face0#I think there's a #t2672052:#, too!")
    sm.moveNpcByTemplateId(KENNETH_ACTOR, True, 170, 100)
    sm.cameraSwitch(13, 3000, 100, 0)
    kenneth("#face1#And I'm sure there's more than those, out there in the world. Maybe you'll be the one to find "
            "them. ")
    sm.forcedFlip(False)
    me("#bKenneth! ")
    kenneth("#face1#Well, you just moved in, and you're already here, hmm? Haha. ")
    me("#bY-yeah, I need, um... ")
    kenneth("#face0#Let me guess: breathing room? Your house was the second I ever built. Incidentally, this was the "
            "first. ")
    kenneth("#face0#I have a soft spot for that house, but objectively speaking, I know it's not the most comfortable "
            "to live in. ")
    kenneth("#face0#Hmm, I have an idea. Give me a minute...")
    sm.sendDelay(300)
    sm.showNpcSpecialActionByObjectId(kenneth_object, "special", 3000)  # drawing
    sm.sendDelay(3000)
    kenneth("#face0#...And done. Tell me what you think of this.")
    sm.blind(1, 150, 0, 300)
    sm.onLayer(900, "0", 0, -80, 12, "Effect/DirectionWz2.img/effect/myHome/1", 4, False, -1, False)
    me("#bIs this a blueprint for a new house...? ")
    alvin("#face1#It's gorgeous! Look at the elegant curve of that mushroom cap roof! ")
    kenneth("#face1#You know, if you're willing to make a few promises, I can give you the blueprint for that house. "
            "What do you say? ")
    sm.offLayer(300, "0", False)
    sm.blind(0, 0, 0, 300)
    me("#bWhat kind of promises? ")
    kenneth("#face0#Oh, nothing too serious. ")
    kenneth("#face0#First, a home is a space that's just for you. So please take this house I'm about to give you and "
            "make it your own.")
    me("#bOf course! ")
    kenneth("#face0#Second, when you're worn out from your adventures, come home and rest up. Home is a place to "
            "recover. ")
    me("#bOf course! ")
    kenneth("#face0#Lastly, please always be friendly and enjoy your time with the residents of Querencia. ")
    me("#bYes, definitely! Those are all things I want to do anyway! Do I really still need to promise? ")
    answer = kenneth("#face1#Hahaha. I can tell you from experience, sometimes when you're tired or busy, you might "
                     "forget about the things you thought you would always do. \r\n#b#L0# I promise, Kenneth. #l\r\n"
                     "#L1# Actually, I don't think I can promise all that.#l")
    if answer == 0:
        kenneth("#face0#Wonderful. I'll look forward to seeing the home you create!")
    else:
        kenneth("#face0#Haha. Well, that's a bit surprising to hear, but I'm sure you'll do well here regardless, "
                "especially with these friends of yours. Do consider what I've said.")
    sm.giveItem(BLUEPRINT, 1)
    sm.setQRValue(BRAND_NEW_HOME, "give", "1")
    kenneth("#face1#[#i2630598:##t2630598#] \r\nNow here, please. Take it. I insist. ")
    kenneth("#face1#You can activate your building list by double-clicking on the blueprint in your Use tab.")
    sm.setQRValue(BRAND_NEW_HOME, "dir", "1")
    sm.onLayer(900, "1", 0, -80, 12, "Effect/DirectionWz2.img/effect/myHomeTuto/5", 4, False, -1, False)
    kenneth("#face0#Go to your home and press the #i3801390# button in the Home menu, select the Henesys two-story "
            "house, choose the roof, outer walls, and windows you like, and start building. ")
    kenneth("#face0#If you have any difficulties, my door is always open. I look forward to seeing your house. Once "
            "it's ready for visitors, of course. ")
    sm.offLayer(300, "1", False)
    me("#bThank you, Kenneth! ")
    alvin("#face2#If the house gets bigger, that means I'll have more space to decorate, right? Haha, nice! ")
    amy("#face2#Let's start building right away! I want to be the first one to see our new digs!")
    sm.completeQuestNoRewards(BRAND_NEW_HOME)
    Home.refreshMenu(sm.getChr())  # GMS opens Build (key 1) as 64605 is handed in
    sm.cameraSwitch(19, 0)
    sm.showQuestCompleteEffect()
    sm.directionSceneEnd(700)
    sm.lockInGameUI(False)
    for npc in (AMY_ACTOR, ALVIN_ACTOR, KENNETH_ACTOR):
        sm.removeNpc(npc)
    sm.warp(KENNETHS_HOUSE, 1)
sm.dispose()
