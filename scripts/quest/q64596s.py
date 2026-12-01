# 64596 [Home] A Surprise Visit (start, Alvin, in your Home): Trudy's visit with Trudy's Cream Bread x50 and Alvin's
# party idea. From a GMS 272.3 packet capture (2026-11-21, recording-03): the camera, the teleport while the screen is
# black, the knocks, Trudy's spawn, walks and flip, the bread, and every line with its #face#. [Home] Housewarming
# Party Prep (64597) is Alvin's next talk (q64597s), as in GMS.
ALVIN = 9400921
AMY = 9400920
TRUDY = 9400926        # portrait
TRUDY_ACTOR = 9400935  # Trudy on the map
CREAM_BREAD = 2010058
KNOCK = "Sound/PL_Sound.img/myHome/"
HOUSE_FLOOR = 3  # GMS spawns Trudy on the house floor (foothold 3, as Alvin and Amy)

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

def trudy(text):
    return npc_line(TRUDY, text)

if not sm.canHold(CREAM_BREAD, 50):
    sm.chat("Make room in your Use inventory first.")
elif not sm.hasQuestCompleted(parentID):
    sm.startQuest(parentID)
    sm.enterNativeCameraDirectionMode()
    sm.cameraSwitch(17, 0, 1000, 2000, -80, 120)
    sm.teleportInScene(0, 100)
    sm.blind(1, 255, 0, 0)
    sm.sendDelay(1200)
    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.playSound(KNOCK + "knock1", 100)
    sm.sendDelay(1000)
    alvin("#face0#Do you hear that sound?")
    sm.playSound(KNOCK + "knock1", 128)
    sm.sendDelay(1000)
    amy("#face0#...?")
    sm.playSound(KNOCK + "knock2", 128)
    sm.sendDelay(1000)
    alvin("#face1#I think someone's here! ")
    me("#bThere's no one around, though...")
    sm.spawnNpcGetObjectId(TRUDY_ACTOR, -250, 100, True, 0, HOUSE_FLOOR)
    sm.showNpcSpecialActionByTemplateId(TRUDY_ACTOR, "summon")
    sm.sendDelay(500)
    trudy("#face0#Heroooooooo! ")
    sm.moveNpcByTemplateId(TRUDY_ACTOR, False, 150, 100)
    sm.sendDelay(3000)
    trudy("#face0#[#i2010058:##t2010058# x50]\r\nIt's a gift... ")
    trudy("#face1#Welcome to our town!")
    sm.giveItem(CREAM_BREAD, 50)
    amy("#face1#Do your parents know what you're up to? ")
    trudy("#face0#Of course! ")
    alvin("#face2#Hey, lucky you, #h0#! Trudy's Cream Bread is famous around here, and for good reason. It's all soft "
          "and silky, like eating a cloud!")
    me("#bSo, ah... Would you like some? ")
    alvin("#face1#Oh, no! It's your gift, #h0#. Savor it. Savor it well. ")
    me("#bThank you, Trudy! I will definitely savor it!")
    sm.flipNpcByTemplateId(TRUDY_ACTOR, True)
    sm.moveNpcByTemplateId(TRUDY_ACTOR, True, 100, 100)
    trudy("#face1#Eeep!")
    sm.removeNpc(TRUDY_ACTOR)
    sm.cameraSwitch(14, 0, 2000, 1000)
    sm.cameraSwitch(19, 0)
    sm.directionSceneEnd(700)
    sm.lockInGameUI(False)
    alvin("#face1#Seems like Trudy really wants to get to know you, #h0#! ")
    me("#bAh, I have nothing to give you in return... ")
    alvin("#face0#Hmm... How about throwing a housewarming party? ")
    amy("#face0#A housewarming party? ")
    me("#bA housewarming party? ")
    alvin("#face1#Let's invite the residents to serve food! And we can invite your close friends, #h0#! ")
    me("#bThat sounds great! ")
    amy("#face1#Woo, par-tay!")
    alvin("#face1#Right, well, let's get to work. Houses don't warm themselves!")
    sm.completeQuestNoRewards(parentID)
    sm.showQuestCompleteEffect()
sm.dispose()
