# 64601 [Home] A Happy Housewarming (start, Amy, in your Home): the party. From a GMS 272.3 packet capture (2026-11-21,
# recording-03): the guests' spawns, the teleport while the screen is black, the seven speech balloons 2 s apart and
# the dims. Alvin, Amy and Kitty leave with the scene; Miranda, Ethan, Kenneth and Trudy stay for [Home] Thanks,
# Miranda / Ethan / Kenneth (64602-64604; myHomeOnUserEnter puts them back if you leave before).
AMY = 9400920
ALVIN_ACTOR = 9400929
AMY_ACTOR = 9400928
ETHAN = 9400923
KENNETH = 9400922
MIRANDA = 9400924
TRUDY_ACTOR = 9400935
KITTY_ACTOR = 9400936
PLAYER = 0  # the balloon over your character
HOUSE_FLOOR = 3  # GMS spawns the guests on the house floor (foothold 3)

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

def spawn(npc, x, flip):
    sm.spawnNpcGetObjectId(npc, x, 100, flip, 0, HOUSE_FLOOR)
    sm.showNpcSpecialActionByTemplateId(npc, "summon")

def balloon(npc, text):
    sm.speechBalloon(True, 0, 0, text, 2000, 1, 0, 0, 0, 4, npc, 0)
    sm.sendDelay(2000)

npc_line(AMY, "#face3#Oh! I think someone's already here!")
sm.enterNativeCameraDirectionMode()
sm.blind(1, 255, 0, 500)
sm.sendDelay(500)
sm.startQuest(parentID)
spawn(ALVIN_ACTOR, -260, True)
spawn(AMY_ACTOR, -210, True)
spawn(ETHAN, -160, True)
sm.teleportInScene(-110, 100)
spawn(KENNETH, -60, False)
spawn(MIRANDA, -10, False)
spawn(TRUDY_ACTOR, 40, False)
spawn(KITTY_ACTOR, 90, False)
sm.blind(1, 255, 0, 0)
sm.sendDelay(1200)
sm.blind(0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(300)
balloon(PLAYER, "#fs15##bThank you all for coming. ")
balloon(KENNETH, "It's good to have everybody here. ")
balloon(ALVIN_ACTOR, "Right? It feels like the town is springing to life! ")
balloon(MIRANDA, "Yeah, it is kinda neat. ")
balloon(ETHAN, "We've got this nice furniture and everything.")
balloon(TRUDY_ACTOR, "Hero, I'll come to play every day!")
balloon(AMY_ACTOR, "Trudyyy! Are you going to play with the hero instead of me?")
sm.blind(1, 255, 0, 500)
sm.sendDelay(500)
for npc in (ALVIN_ACTOR, AMY_ACTOR, KITTY_ACTOR):
    sm.removeNpc(npc)
sm.completeQuestNoRewards(parentID)
sm.blind(1, 255, 0, 0)
sm.showQuestCompleteEffect()
sm.sendDelay(1200)
sm.blind(0, 0, 0, 1000)
sm.sendDelay(1400)
sm.directionSceneEnd(700)
sm.lockInGameUI(False)
sm.dispose()
