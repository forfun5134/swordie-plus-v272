# Querencia Town Square scene (871000012): [Home] A Tour of Town Square (64595). From a GMS packet capture
# (2026-11-21, Sena; recording-02, v272.3): spawns, moves, flips, emotions, the camera and every line with its #face#.
# Only the answer "I would appreciate the difference, Amy." was captured; the other answer's lines are from footage
# (2026-11-20) with the default face.
#
# The camera is GMS's own (CAMERA_SWITCH, 272.3): zooms on map positions (17), jumps (12) and pans by an offset (13),
# sent as captured and not waited for, so pans run during other actions as in GMS.
from net.swordie.ms.connection.packet.field import ScenePacket
AMY = 9400920        # portraits (inner speakers)
ALVIN = 9400921
ETHAN = 9400923
MIRANDA = 9400924
TRUDY = 9400926
AMY_ACTOR = 9400928  # on the map
ALVIN_ACTOR = 9400929
ETHAN_ACTOR = 9400932
MIRANDA_ACTOR = 9400933
TRUDY_ACTOR = 9400935
CAT_ACTOR = 9400936
TOUR = 64595
TOWN_SQUARE = 871000000
EMOTION = "Effect/OnUserEff.img/emotion/"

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

def alvin(text):
    return npc_line(ALVIN, text)

def emotion(name, npc_object=0, ms=0):
    sm.showEffect(EMOTION + name, ms, 0, 0, 0, npc_object, True, 0)

def spawn(npc, x, flip):
    object_id = sm.spawnNpcGetObjectId(npc, x, 300, flip)
    sm.showNpcSpecialActionByTemplateId(npc, "summon")
    return object_id

if sm.hasQuest(TOUR):
    # GMS slows the walk for this scene as the map loads (FORCED_STAT_SET 0x1400, 55 and 55; re-exported
    # recording-02); the next map entry's FORCED_STAT_RESET clears it
    sm.getChr().write(ScenePacket.forcedStatBytes(0x1400, 55, 55))
    sm.enterNativeCameraDirectionMode()
    sm.removeAdditionalEffect()
    spawn(ALVIN_ACTOR, -830, True)
    amy_object = spawn(AMY_ACTOR, -350, True)
    spawn(MIRANDA_ACTOR, 70, False)
    spawn(ETHAN_ACTOR, 500, False)
    sm.showNpcSpecialActionByTemplateId(MIRANDA_ACTOR, "special", -1)  # sketching
    trudy_object = spawn(TRUDY_ACTOR, 1300, False)
    spawn(CAT_ACTOR, 1350, False)

    # The square, zoomed out, panned left to right (GMS: CameraZoom 0.6 at (-800, 150), a 5 s pan by 1500 starting
    # 0.2 s before the screen goes black).
    sm.cameraSwitch(17, 0, 1000, 600, -800, 150)
    sm.sendDelay(770)
    sm.cameraSwitch(13, 5000, 1500, 0)
    sm.createFieldTextEffect("#fs20#Querencia Town Square", 50, 2000, 6, -50, -50, 1, 4, 0, 0, 0)
    sm.sendDelay(200)
    sm.blind(1, 255, 0, 0)
    sm.sendDelay(1200)
    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.sendDelay(4000)
    # Kenneth's house, the right of the square, the left of the square
    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)
    sm.blind(0, 0, 0, 1000)
    sm.cameraSwitch(17, 0, 500, 1000, 900, -450)
    sm.sendDelay(2000)
    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)
    sm.blind(0, 0, 0, 1000)
    sm.cameraSwitch(12, 0, 800, 150)
    sm.sendDelay(2000)
    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)
    sm.blind(0, 0, 0, 1000)
    sm.cameraSwitch(12, 0, -290, 150)
    sm.sendDelay(2000)

    # Amy
    sm.cameraSwitch(17, 0, 1000, 2000, -330, 320)
    sm.sendDelay(500)
    emotion("oh")
    sm.sendDelay(500)
    me("#b!!!")
    sm.cameraSwitch(13, 0, -300, 0)
    me("#bH-hey!")
    sm.forcedMove(False, 400)
    sm.sendDelay(500)
    sm.cameraSwitch(13, 2000, 300, 0)
    sm.flipNpcByTemplateId(AMY_ACTOR, True)
    emotion("whatl", amy_object)
    sm.sendDelay(1500)
    emotion("oh", amy_object)
    sm.sendDelay(1000)
    sm.flipNpcByTemplateId(AMY_ACTOR, False)
    sm.sendDelay(500)
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 100, 100)
    me("#bOh, no you don't! We need to talk, right now! ")
    amy("#face3#What... What are you doing? What's wrong?!")
    sm.flipNpcByTemplateId(AMY_ACTOR, True)
    sm.sendDelay(500)
    sm.flipNpcByTemplateId(AMY_ACTOR, False)
    sm.sendDelay(500)
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 50, 100)
    sm.forcedMove(False, 170)
    sm.cameraSwitch(13, 2000, 150, 0)
    sm.sendDelay(2000)
    me("#bI caught you! ")
    sm.flipNpcByTemplateId(AMY_ACTOR, True)
    amy("#face3#Ah, ahem. What's going on? ")
    me("#bYou remember me, right? That home you sold me is nothing like in the flyer! ")

    # Alvin
    sm.removeNpc(ALVIN_ACTOR)
    spawn(ALVIN_ACTOR, -550, True)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(ALVIN_ACTOR, False, 250, 100)
    amy("#face3#The picture came out a little big, true, but... I DID say it was modest, didn't I?! ")
    sm.sendDelay(1000)
    alvin("#face3#Amy...? Wait, did Amy sell you that place, #h0#? ")
    emotion("ddam", amy_object)
    amy("#face3#B-brother?! What are you doing here? ")
    me("#bBrother, huh? ")
    alvin("#face3#She's my twin sister. ")
    alvin("#face4#Amy, how could you sell a house you don't even own? ")
    amy("#face4#I do so own it! Er, did so! I bought it, and I sold it, fair and square! ")
    alvin("#face4#With what money?!")
    amy("#face4#I made a deal, all right? The previous owner sold it to me for 50 grand! ")
    me("#b50,000 Mesos? You sold it to me at a THOUSAND percent markup?! ")
    amy("#face4#So what if I did? House flipping is a legitimate business! They said so on the radio! ")
    alvin("#face3#Amy... I didn't raise you like this. ")
    amy("#face4#No! You didn't! I raised myself! So don't make that stupid pouty face again, I can't STAND it! ")
    alvin("#face4#Amy... give back the money. ")
    amy("#face4#... ")
    alvin("#face4#... ")
    me("#b... ")
    amy("#face3#No, this was a fair deal! We even signed a contract!")
    alvin("#face4#Come on, return the difference. You know it's the right thing to do. ")
    answer = amy("#face3#... \r\n#b#L0# I would appreciate the difference, Amy.#l\r\n"
                 "#L1# She's right, a deal's a deal.#l")
    if answer == 1:
        amy("#face0#Really? I knew it! You're such a foo...riend! Fooriend! Yep, totally not a fool, that's just how "
            "I say 'friend.' Fooriend. Hee-hee.")
        amy("#face0#Anyway, today's a new day! I'm gonna do my best!")
        alvin("#face0#...Sure you will.")
        amy("#face0#Ah! You came out to see the square, right? Let me guide you! We'll go together!")
    else:
        sm.systemMessage("Spoiler alert: No mesos will be changing hands here!")
        amy("#face3#...Ugh, fine. Tank my whole business model, why don'tcha? I even cleaned the place! ")
        alvin("#face1#That's my Amy. A heart of reluctant gold. ")
        alvin("#face1#Shall we take that turn around the square again? ")

    # Miranda
    sm.flipNpcByTemplateId(AMY_ACTOR, False)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 100, 100)
    sm.sendDelay(300)
    sm.forcedMove(False, 110)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(ALVIN_ACTOR, False, 100, 100)
    sm.cameraSwitch(13, 1000, 150, 0)
    sm.sendDelay(2000)
    alvin("#face1#Hi, Miranda. Sketching again today? This really is great weather for some inspiration, huh?")
    npc_line(MIRANDA, "#face0#Hi, Alvin. Hi, Amy. You're just in time for my latest brainstorm: Rice puff alarm clock! "
                      "What do you think? ")
    amy("#face3#Yeeeahhh... I love it! Whatever it is. ")
    amy("#face1#Always glad to help with your work, Miranda. Show me when you're done sketching! ")
    alvin("#face1#Here, say hello! This is #h0#. They moved into the house next to us. ")
    alvin("#face1##h0#, this is Miranda, an artist of many talents. These days, she makes interior accessories. "
          "Unless you've changed fields again? ")
    npc_line(MIRANDA, "#face0#Nope, still working my home design magic! ")
    npc_line(MIRANDA, "#face0#It's nice to meet you, #h0#.")
    alvin("#face1#You got anything new to show? I really like your work. ")
    npc_line(MIRANDA, "#face0#Ahh, not today, I'm afraid. ")
    alvin("#face1#That's too bad. I'll just have to stop by again soon! Bye!")

    # Ethan
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 380, 100)
    sm.sendDelay(300)
    sm.forcedMove(False, 420)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(ALVIN_ACTOR, False, 350, 100)
    sm.sendDelay(300)
    sm.cameraSwitch(13, 3000, 450, 0)
    sm.sendDelay(3000)
    npc_line(ETHAN, "#face1#Whoa, doesn't Miranda look amazing today? Just like every day... ")
    amy("#face0#If Miranda heard you say that, you'd be a crater!")
    npc_line(ETHAN, "#face2#Nuh-uh. ")
    amy("#face0#Oh, grow up and say hi! This is #h0#, the new next-door neighbor. ")
    npc_line(ETHAN, "#face1#Hey, nice to meet you. I'm Ethan. Querencia's future number-one carpenter! Haha.")
    me("#bNice to meet you too, I'm #h0#. My house is going to need a lot of furnishings, actually. Maybe you could "
       "make me a table?")
    npc_line(ETHAN, "#face0#Ooh! Almost forgot, I've got an appointment to get to. Busy day and all, ha.")
    sm.moveNpcByTemplateId(ETHAN_ACTOR, True, 500, 100)
    sm.sendDelay(500)
    sm.flipNpcByTemplateId(AMY_ACTOR, True)
    sm.removeNpc(CAT_ACTOR)
    spawn(CAT_ACTOR, 50, True)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(CAT_ACTOR, False, 200, 100)
    amy("#face3#Ethan, you are the absolute WORST liar! ")
    alvin("#face0#Amy, you can't just say that to people... ")

    # Trudy's Bakery, Kenneth's home
    sm.flipNpcByTemplateId(AMY_ACTOR, False)
    sm.sendDelay(500)
    sm.moveNpcByTemplateId(AMY_ACTOR, False, 450, 100)
    sm.sendDelay(600)
    sm.forcedMove(False, 500)
    sm.moveNpcByTemplateId(ALVIN_ACTOR, False, 450, 100)
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(CAT_ACTOR, False, 400, 100)
    sm.cameraSwitch(13, 4000, 500, 0)
    sm.sendDelay(1000)
    alvin("#face1#Unfortunately, Ethan's still a student. He doesn't sell the furniture he makes. ")
    alvin("#face0#He's running the workshop for his teacher, Mr. Carpenter, while he's away. ")
    me("#bAh, I see.")
    amy("#face1#That's Trudy's Bakery behind us, by the way. I mean, it's not actually HER bakery. She's like seven "
        "years old. Her parents just named it after her. ")
    alvin("#face0#And this is Kenneth's home. He's our local architect. His place is always open to residents. ")
    sm.cameraSwitch(13, 3000, 0, -650)
    sm.sendDelay(2000)
    alvin("#face0#Hmm, it doesn't look like he's home right now. I'll introduce you later.")
    sm.sendDelay(1000)
    sm.cameraSwitch(13, 0, 0, 650)
    alvin("#face0#Ethan's furniture store is further down. Past that, you'll see the entrance to the forest. And "
          "that's the town square in a nutshell!")

    # Trudy
    sm.moveNpcByTemplateId(TRUDY_ACTOR, True, 250, 100)
    sm.cameraSwitch(13, 2000, 100, 0)
    npc_line(TRUDY, "#face1#Brotherrr! Sisterrr! Kittyyy! ")
    alvin("#face2#Trudy. Hey, watch your step.")
    sm.sendDelay(1000)
    npc_line(TRUDY, "#face0#Who is thisss? ")
    alvin("#face1#A hero who moved into the house next door today. ")
    npc_line(TRUDY, "#face0#A he... ro? ")
    sm.showNpcSpecialActionByTemplateId(TRUDY_ACTOR, "eye", 5000)
    me("#bErr, nice to meet you, Trudy... ")
    emotion("flower", trudy_object, 10000)
    npc_line(TRUDY, "#face1#Eeep!")
    sm.sendDelay(1000)
    sm.flipNpcByTemplateId(TRUDY_ACTOR, False)
    sm.sendDelay(500)
    sm.moveNpcByTemplateId(TRUDY_ACTOR, False, 500, 100)
    sm.moveNpcByTemplateId(CAT_ACTOR, False, 1000, 100)
    sm.removeNpc(ETHAN_ACTOR)
    amy("#face2#Heeey, Trudy, are you being shy right now? Aww! You're so cute! ")
    alvin("#face1#It's probably because you're a stranger. It's been a long time since a new person moved into this "
          "town. Guess it is pretty exciting. Makes you wonder what'll happen next.")
    sm.flipNpcByTemplateId(AMY_ACTOR, True)
    sm.cameraSwitch(13, 2000, -100, 0)
    amy("#face2#And it's all thanks to me! ")
    alvin("#face2#Heh. Well then, shall we head home? ")
    sm.sendDelay(1000)
    sm.forcedFlip(False)
    sm.flipNpcByTemplateId(ALVIN_ACTOR, True)
    sm.cameraSwitch(13, 3000, -1000, 0)
    sm.sendDelay(2000)
    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)
    sm.completeQuestNoRewards(TOUR)
    sm.directionSceneEnd(700)
    sm.lockInGameUI(False)
    for npc in (ALVIN_ACTOR, AMY_ACTOR, MIRANDA_ACTOR, TRUDY_ACTOR, CAT_ACTOR):
        sm.removeNpc(npc)
    sm.warp(TOWN_SQUARE, 3)
sm.dispose()
