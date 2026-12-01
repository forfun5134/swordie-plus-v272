# Mushroom Park (871000010), [Home] A Place of Your Own (64590): Amy sells you the house. From a GMS packet capture
# (2026-11-21, Sena): positions, moves, flips, music, dims, the contract, the picture, every line and its #face# are
# as GMS sent them. Only the answer "Just show me where to sign!" was captured; the other three answers' lines are
# from footage (2026-11-20), with #face3# (Sena, 2026-11-21: the same face as "Oh, wow!"). Ends 500763 (with GMS's record), 64590, starts 64591 and returns
# you to the map you came from (64590 rMap).
AMY = 9400920        # portrait (inner speaker)
AMY_ACTOR = 9400928  # Amy on the map
PLACE_OF_YOUR_OWN = 64590
HOME_SWEET_HOME = 64591
TUTORIAL = 500763
HOME_RECALL_SCROLL = 2630583
HENESYS = 100000000

import time

# Dialogue exactly as GMS sends it (packet capture 2026-11-21): NPC lines are box chat with param 0x25 (not
# cancellable, override speaker, box chat) and the portrait NPC as the inner speaker; the player's lines are param
# 0x39 (not cancellable, flipped, player as speaker, box chat). The texts carry GMS's own #face# and #b codes.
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


def amy(text):
    return npc_line(AMY, text)

if sm.hasQuest(PLACE_OF_YOUR_OWN):
    sm.enterNativeCameraDirectionMode()
    sm.removeAdditionalEffect()
    sm.changeBGM("Bgm00.img/Silence", 0, 0)
    sm.spawnNpc(AMY_ACTOR, 3900, 115, False)
    sm.showNpcSpecialActionByTemplateId(AMY_ACTOR, "summon")
    sm.changeBGM("Bgm00/FloralLife", 0, 0)
    sm.cameraSwitch(9)  # GMS 272.3
    sm.forcedMove(False, 230)
    sm.sendDelay(1000)
    sm.moveNpcByTemplateId(AMY_ACTOR, True, 100, 100)
    sm.sendDelay(2000)
    amy("#face3#Oh, wow! Are you here because of the flier? Like, it actually worked? Sweet!")
    sm.flipNpcByTemplateId(AMY_ACTOR, False)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 150, 100)
    sm.sendDelay(1000)
    amy("#face2#Well, geez, don't just stand there! Or sit there!")
    sm.sendDelay(1000)
    sm.forcedMove(False, 120)
    sm.cameraSwitch(18, 1000, 1000, 2000, 150, 100)  # GMS 272.3: the zoom on Amy as you walk up (relative to you)
    sm.sendDelay(1000)
    sm.flipNpcByTemplateId(AMY_ACTOR, True)
    sm.sendDelay(300)
    amy("#face2#Now of course, this isn't exactly 'Mushrooms of the Rich and Famous.' Keywords for this property are "
        "'cozy,' 'neat,' 'comfortable,' 'simple,' and most of all, 'modest.'")
    amy("#face1#Just picture yourself, lounging in your warm bed after a busy day of adventuring. Birds chirping "
        "outside your window, curtains wafting in the breeze... It's peak relaxation!")
    amy("#face1#A home is a place of memories, so I made sure to clear out all that old junk to make room for the new "
        "owner's memories. Witness the potential of an empty house! ")
    while True:
        answer = amy("#face2#500,000 Mesos, and this charming little abode is yours! Can't say no to that, right?\r\n"
                     "#b#L0# Just show me where to sign!#l\r\n"
                     "#L1# I feel like this isn't a decision to make lightly.#l\r\n"
                     "#L2# Why is this place so cheap, anyway?#l\r\n"
                     "#L3# How many times have you practiced that speech?#l")
        if answer == 0:
            break
        if answer == 1:
            amy("#face3#I'm not going to lie... you're the 8,000th person to ask about the place today. Fortune favors the "
                "bold, you know what I'm saying?")
        elif answer == 2:
            amy("#face3#Why, you ask? Well, um, that's an excellent and very reasonable question... Er...")
            amy("#face3#...I'm not sure how I feel about selling this place given the circumstances, but I suppose you "
                "deserve an answer.")
            amy("#face3#My parents are Explorers. Certainly not as famous as you, but they're still doing their part for "
                "Maple World. They care about peace... more than they care about me and my brother, apparently. "
                "*sniff*")
            amy("#face3#Still, they say worry and longing are greater than resentment. I haven't heard from them in "
                "years... So, I'm selling my house to venture out and find my parents. That means Everything! "
                "Must! Go!")
        elif answer == 3:
            amy("#face3#Wow, you really are the suspicious type, huh? Have you never heard anyone speak from the heart?")
            amy("#face3#Because that was straight from the heart! Right from the deepest depths! I'm passionate about real "
                "estate!")
        else:
            break
    if answer == 0:
        amy("#face2#Good! Just sign on the dotted line. ")
        sm.blind(1, 200, 0, 1300)
        sm.sendDelay(1600)
        sm.sayMonologue("#fs25##e[Mushroom House Contract]", False)
        sm.sayMonologue("#fs14#Both the seller and the buyer sign a sales contract for the property indicated below "
                        "as described in the following text.", False)
        sm.sayMonologue("#fs20#Location: Maple World, Victoria Island, Querencia Town, #11 Mushroom Road", False)
        sm.sayMonologue("#fs20#Sale Price: 500,000 Mesos", False)
        sm.sayMonologue("#fs20#Contract Date: " + time.strftime("%y/%m/%d", time.gmtime()), False)
        sm.sayMonologue("#fs12#(Absolutely no refunds under any circumstances! Caveat emptor! Seize the day!)", False)
        sm.sayMonologue("#fs15#Seller: Amy", False)
        sm.sayMonologue("#fs15#Buyer: #h0#", True)
        sm.blind(0, 0, 0, 1300)
        sm.sendDelay(1600)
        sm.giveItem(HOME_RECALL_SCROLL)
        amy("#face1#It's so nice! Here's your #i2630583:##t2630583#. If you double-click it, you can move to your house "
            "directly.")
        amy("#face2#How do you move without your #t2630583#? Fear not! There are so many ways!")
        sm.onLayer(900, "0", 0, -80, 12, "Effect/DirectionWz2.img/effect/myHomeTuto/0", 4, False, -1, False)
        amy("#face1#You can press the [Go Home] button in the character hotkeys to move.")
        amy("#face1#Or, you can press the [Go Home] button in the character information window to move.")
        sm.offLayer(300, "0", False)
        amy("#face1#I have another appointment, so I don't think I can tag along with you... but you'll be fine "
            "without me, right?")
        amy("#face3#All righty! This is your chance to truly embrace the simple life here! Now then, I'll... "
            "#fs8#(maybe)...#fs12# see you next time!")
        sm.setQRValue(TUTORIAL, "cid", str(chr.getId()))
        sm.completeQuestNoRewards(TUTORIAL)
        sm.completeQuestNoRewards(PLACE_OF_YOUR_OWN)
        sm.startQuestNoCheck(HOME_SWEET_HOME)
    sm.directionSceneEnd(700)
    sm.lockInGameUI(False)
    back = sm.getQRValue(PLACE_OF_YOUR_OWN, "rMap")
    sm.removeNpc(AMY_ACTOR)
    sm.warp(int(back) if back and back.isdigit() else HENESYS, 0)
sm.dispose()
