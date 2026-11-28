# The Asura Crisis (Lv 101, quests 65507-65548, Momijigaoka 874000000): shared by its quest and field scripts (execfile).
# The quests carry no Say text; the lines are as the GMS "Sengoku Returns: The Asura Crisis" playthrough shows them
# (player lines: the "all other classes" ones).

execfile("scripts/quest/_dialogue.py")

SAKUNO = 9401178
HARUAKI = 9401179
SHINGEN = 9401180
KENSHIN = 9401181
MOURI = 9401182
AYAME = 9401183
KENGO = 9401184
YUKIMORI = 9401186
MAPLE_ADMINISTRATOR = 9010000
KINO_KONOKO = 9401185
ASIA = 9401209
ODA_MECHA_WARRIOR = 9401210
ODA_SPIRIT_WALKER = 9401212
NIWA_NAGAHIDE = 9401191
ODA_NOBUNAGA = 9401207
SAKUNO_CHAMBERS_NPC = 9401215  # the Sakuno who stands in her chambers
TARO = 9401194
RINGO = 9401195
SABURO = 9401196
MITSUHIDE = 9401197  # Kengo unmasked
# the Honnou-ji flashback cast
PAST_NOBUNAGA = 9401190
PAST_MITSUHIDE = 9401189
NOHIME = 9401192  # "Princess No"
MORI_RANMARU = 9401193
SANADA_YUKIMURA = 9401187

MOMIJIGAOKA = 874000000
SAKUNOS_CAMP = 874000050
ARRIVAL_SCENE = 874000001
CHERRY_GROVE_SCENE = 874000002
HIDDEN_MANA_SHRINE = 874000900
MUSHROOM_SHRINE_SCENE = 874000003
SPEECH_SCENE = 874000004
KAMUNA_SCENE = 874000024
YOKAI_ADVANCE = 874001100
ODA_SCENE = 874000006
SAKUNOS_CHAMBERS = 874000051
FORT_GATE_SCENE = 874000009
ALTAR_SCENE = 874000015
HONNOUJI_PAST_SCENE = 874000012  # "Honnou-ji, The Past" title card
HONNOUJI_HALL_SCENE = 874000014
HONNOUJI_WALL_SCENE = 874000013
MITSUHIDE_DUEL = 874000016
RESCUE_SCENE = 874000017
ESCAPE_RUN = 874000018  # the walk out of Fort Asura; its scene portals (pt0-pt3) show the soldiers' thanks
KENSHIN_SCENE = 874000019
SHINGEN_SCENE = 874000020
NIGHT_MEMORY = 874000021  # Sakuno and Kengo, the night before she left
PALACE_NIGHT = 874000022
KAMUNA_FINAL = 874000023

BACK_TO_MOMIJIGAOKA = 65507
A_ROYAL_SUMMONS = 65508
A_WANDERING_SWORDSMAN = 65509
AYAMES_INVESTIGATION = 65510
AMBUSH_THE_ODA = 65511
ODAS_FORTRESS = 65517
HEAVY_IS_THE_HEAD = 65518
AN_ELEMENTAL_PROBLEM = 65519
THE_PRINCESSS_SPEECH = 65520
YOKAI_ADVANCE_QUEST = 65521
# Kenshin's and Shingen's event minigames and the blocked event dailies after them, completed by the Yokai Advance
# run along with its own quest. 65527 is held back: 65534 Oda's Awakening asks only for it, so finishing it here
# would light Sakuno's bulb before the story reaches the fortress. q65533s completes it.
ELEMENT_SIDE_QUESTS = (65522, 65523, 65525, 65526)
THE_MANA_HEIST = 65527
AN_UNEXPECTED_CONVERSATION = 65524
SEEKING_SAKUNO = 65531
THE_REVELATION = 65532
FIND_THE_PRINCESS = 65533
ODAS_AWAKENING = 65534
PROMISES_AND_BETRAYAL = 65535
WARS_END = 65536  # infoex "boss" = 1 once Mitsuhide falls
CHAOS_AND_REASON = 65538
CRISIS_AVERTED = 65539
A_SECRET_PROMISE = 65540
SACRIFICES_REWARD = 65541
TO_MOMIJIGAOKA = 65542
# Ayame's shrine quests (65511-65515) wait for this record's "field" value to be 1
ASURA_RECORD = 501104


ODA_SPEARMAN = 9601547  # Fort Asura 1F
ODA_MECHA_INFANTRY = 9601543  # Fort Asura 2F
MITSUHIDE_MOB = 9601505  # the story Mitsuhide (Lv 119); the boss versions are 9601622/9601623
MITSUHIDE_DUEL_HP = 30000000  # its data HP is 150m, far past a Lv 101 quest; the duel spawns it with this instead


def scene_npcs(*placements):
    """Puts out scene NPCs, (id, x, y, faceLeft) each, and returns their object ids."""
    objs = []
    for npc, x, y, face_left in placements:
        obj = sm.sendNpcController(npc, x, y, face_left)
        sm.showNpcSpecialActionByObjectId(obj, "summon", 0)
        objs.append(obj)
    return objs


def scene_open(hide=True):
    sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
    sm.blind(True, 255, 0, 0, 0, 0)
    if hide:
        sm.hideUser(True)


def scene_reveal():
    sm.sendDelay(1000)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1200)


def scene_close(objs, warp_to=None):
    sm.blind(True, 255, 0, 0, 0, 600)
    sm.sendDelay(900)
    for obj in objs:
        sm.sendNpcController(obj, False)
    sm.hideUser(False)
    if warp_to is not None:
        # the warp ends the scene (endSceneOnFieldLeave); unlocking first shows the UI over the black before the
        # map change fades again
        sm.warp(warp_to, 0)
    else:
        sm.lockInGameUI(False, True)


def oda_waves(ground, left, right, timeout_map, goal_text, waves=5, per_wave=10, seconds=15 * 60):
    """A timed room of Oda soldiers: waves along one stretch of ground, a kill counter, and a warp to timeout_map when
    the clock runs out. Returns once every wave is down. The rooms hold no mobs of their own, so these are Fort Asura's
    own floor mobs."""
    sm.createClock(0, 0, seconds)
    sm.warpFieldLaterIfStillIn(seconds * 1000, timeout_map)
    sm.progressMessageFont(3, 20, 15, 0, goal_text)
    goal = waves * per_wave
    killed = 0
    for wave in range(waves):
        for i in range(per_wave):
            x = left + (right - left) * i // (per_wave - 1)
            sm.spawnMob(ODA_SPEARMAN if i % 2 == 0 else ODA_MECHA_INFANTRY, x, ground, False)
        for i in range(per_wave):
            sm.waitForMobDeath(ODA_SPEARMAN, ODA_MECHA_INFANTRY)
            killed += 1
            sm.progressMessageFont(3, 20, 15, 0, "Enemies Defeated: %d/%d" % (killed, goal))


def caption(text):
    sm.createFieldTextEffect("#fnArial##fs18#" + text, 100, 1000, 6, -50, -50, 1, 4, 0, 0, 0)


def say(npc, text, first=False):
    setSpeaker(SPEAKER_NPC, npc, BOX, 1)
    sm.setInnerOverrideSpeakerTemplateID(npc)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def me(text, npc=HARUAKI, first=False):
    # the player, on the left of the box (the NPC id only anchors the dialog)
    setSpeaker(SPEAKER_NPC, npc, BOX_FLIP, 1)
    sm.setInnerOverrideSpeakerTemplateID(0)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def ask(npc, text):
    setSpeaker(SPEAKER_NPC, npc, BOX_CLOSEABLE, 1)
    sm.setInnerOverrideSpeakerTemplateID(npc)
    return sm.sendAskYesNo(text)
