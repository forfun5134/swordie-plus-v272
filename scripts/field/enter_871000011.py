# Little Mushroom House (871000011): the first trip home during [Home] Home Sweet Home (64591), see Home.goHome.
# From a GMS packet capture (2026-11-21, Sena): sounds, moves, flips, dims, emotions, the chair, Alvin and every line
# with its #face# are as GMS sent them. A second capture (with camera and teleport packets) gives the camera
# switches and the teleport into the house while the screen is black (-270, 110).
# Ends 64591, starts [Home] A Sunny Space (64592) and goes into your Home.
from net.swordie.ms.client.character.home import Home

ALVIN = 9400921        # portrait (inner speaker)
ALVIN_ACTOR = 9400929  # Alvin on the map
HOME_SWEET_HOME = 64591
SUNNY_SPACE = 64592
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


def alvin(text):
    return npc_line(ALVIN, text)

if sm.hasQuest(HOME_SWEET_HOME):
    sm.lockInGameUI(True, False)
    # GMS v272.3 toggles the chairs with SET_MAP_TAGGED_OBJECT_SMOOTH_VISIBLE (opcode 129, byte count), not VISIBLE (130)
    sm.removeAdditionalEffect()
    sm.setMapTaggedObjectSmoothVisible("chair02", False, 0, 0)
    sm.setMapTaggedObjectSmoothVisible("chair03", False, 0, 0)
    sm.playSound("Sound/PL_Sound.img/myHome/birdsong", 100)
    sm.sendDelay(300)
    sm.cameraSwitch(8)  # GMS 272.3: the camera follows the walk to the door
    sm.forcedMove(False, 720)
    sm.cameraSwitch(13, 2500, 400, 0)
    sm.sendDelay(4500)
    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)
    sm.cameraSwitch(17, 0, 1000, 2000, -80, 120)  # GMS 272.3: the zoom on the room
    sm.teleportInField(-270, 110)  # GMS's teleport (packet capture 2026-11-21, with camera packets)
    sm.blind(1, 255, 0, 0)
    sm.sendDelay(1200)
    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.sendDelay(500)
    me("#b...?")
    sm.playSound("Sound/PL_Sound.img/myHome/wind", 100)
    sm.forcedMove(False, 250)
    me("#bWait, is this where I'm supposed to be?")
    sm.showEffect(EMOTION + "whatl", 0, 0, 0, 0, 0, True, 0)
    sm.sendDelay(1500)
    sm.forcedFlip(True)
    sm.sendDelay(500)
    sm.forcedMove(True, 10)
    sm.showEffect(EMOTION + "what", 0, 0, 0, 0, 0, True, 0)
    sm.sendDelay(1500)
    sm.blind(1, 200, 0, 1300)
    sm.sendDelay(1600)
    sm.sayMonologue("#fs30#Cozy#fs20#, neat, most of all #fs30#modest#fs20#...", True)
    sm.sayMonologue("A home is a place of memories, so I made sure to #fs30#clear out all that old junk#fs20# to make "
                    "room for the new owner's memories. ", True)
    sm.blind(0, 0, 0, 1300)
    sm.sendDelay(1600)
    me("#b...")
    sm.showEffect(EMOTION + "shade", 0, 0, 0, 0, 0, True, 0)
    me("#b...500,000 Mesos for THIS?!")
    sm.showEffect(EMOTION + "shade", 3000, 0, 0, 0, 0, True, 0)
    sm.sendDelay(500)
    sm.forcedMove(True, 50)
    sm.sendDelay(1000)
    sm.forcedAction(29, 1000)  # sits down on the chair...
    sm.sendDelay(1000)
    sm.setMapTaggedObjectSmoothVisible("chair01", False, 0, 0)
    sm.setMapTaggedObjectSmoothVisible("chair02", True, 0, 0)  # ...and it breaks
    # GMS (raw capture, found by ChatGPT): a tagged-object animation command for chair02 about 190 ms after it shows,
    # with the crash sound; without it the client loops the break
    sm.sendDelay(190)
    sm.setMapTaggedObjectAnimation("chair02", 0)
    sm.playSound("Sound/PL_Sound.img/myHome/crash", 100)
    sm.forcedInput(4)  # down: left crouching on the floor
    sm.showEffect(EMOTION + "shade", 0, 0, 0, 0, 0, True, 0)
    me("#b...")
    alvin_object = sm.spawnNpcGetObjectId(ALVIN_ACTOR, -270, 100, True, 1000)  # GMS: fades in (1000 in his spawn)
    sm.showNpcSpecialActionByTemplateId(ALVIN_ACTOR, "summon")
    sm.sendDelay(300)
    sm.moveNpcByTemplateId(ALVIN_ACTOR, False, 100, 100)
    sm.sendDelay(300)
    sm.showEffect(EMOTION + "oh", 0, 0, 0, 0, alvin_object, True, 0)
    sm.sendDelay(1000)
    alvin("#face3#Gah! You scared me! Who are you? ")
    sm.forcedInput(0)
    sm.sendDelay(1000)
    me("#bUmm... I'm the owner. I just moved in. ")
    alvin("#face3#Moved in? Hmm... I thought this place was unoccupied, but clearly not. ")
    alvin("#face1#My name is Alvin. I live next door. It's quite nice to meet you, new neighbor! ")
    me("#bNice to meet you too, though I have to admit, I'm not sure about this place... ")
    alvin("#face2#Hmm... It's cozy, but it should be fine if it's just you here. Once you straighten the place up, "
          "it'll be great! Here, let me help you. ")
    alvin("#face1#We should do something about this broken chair first. ")
    alvin("#face1#I'll clean this up, so why don't you move the bed near a sunny window? ")
    sm.onLayer(900, "0", 0, -80, 12, "Effect/DirectionWz2.img/effect/myHomeTuto/2", 4, False, -1, False)
    alvin("#face1#You can enter layout mode, where you can move furnishings, by pressing #i3801392##t3801392# in the "
          "Home menu.")
    alvin("#face1#After clicking the bed in layout mode, click the location you want for it. That's it!")
    sm.offLayer(300, "0", False)
    alvin("#face2#Would you like to try it? Move the bed wherever you want and then talk to me again.")
    sm.completeQuestNoRewards(HOME_SWEET_HOME)
    sm.startQuestNoCheck(SUNNY_SPACE)
    sm.cameraSwitch(14, 0, 2000, 1000)  # GMS 272.3: the camera back as the scene ends
    sm.cameraSwitch(19, 0)
    sm.directionSceneEnd(700)
    sm.lockInGameUI(False)
    sm.removeNpc(ALVIN_ACTOR)
    Home.goHome(chr)  # before dispose(): dispose stops the script
    sm.dispose()
else:
    sm.dispose()
