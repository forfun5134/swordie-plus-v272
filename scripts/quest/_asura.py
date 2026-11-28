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

MOMIJIGAOKA = 874000000
SAKUNOS_CAMP = 874000050
ARRIVAL_SCENE = 874000001
CHERRY_GROVE_SCENE = 874000002
HIDDEN_MANA_SHRINE = 874000900
MUSHROOM_SHRINE_SCENE = 874000003
SPEECH_SCENE = 874000004
KAMUNA_SCENE = 874000024
YOKAI_ADVANCE = 874001100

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
# Kenshin's and Shingen's event minigames and the blocked event dailies after them. The story needs 65527 done
# (65534 Oda's Awakening asks for it), so the Yokai Advance run completes this side branch along with its own quest.
ELEMENT_SIDE_QUESTS = (65522, 65523, 65525, 65526, 65527)
TO_MOMIJIGAOKA = 65542
# Ayame's shrine quests (65511-65515) wait for this record's "field" value to be 1
ASURA_RECORD = 501104


ODA_SPEARMAN = 9601547  # Fort Asura 1F
ODA_MECHA_INFANTRY = 9601543  # Fort Asura 2F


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


def me(text, npc=HARUAKI):
    # the player, on the left of the box (the NPC id only anchors the dialog)
    setSpeaker(SPEAKER_NPC, npc, BOX_FLIP, 1)
    sm.setInnerOverrideSpeakerTemplateID(0)
    return sm.sendSay(text)


def ask(npc, text):
    setSpeaker(SPEAKER_NPC, npc, BOX_CLOSEABLE, 1)
    sm.setInnerOverrideSpeakerTemplateID(npc)
    return sm.sendAskYesNo(text)
