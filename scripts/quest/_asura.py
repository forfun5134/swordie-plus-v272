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

MOMIJIGAOKA = 874000000
SAKUNOS_CAMP = 874000050
ARRIVAL_SCENE = 874000001
CHERRY_GROVE_SCENE = 874000002
HIDDEN_MANA_SHRINE = 874000900

BACK_TO_MOMIJIGAOKA = 65507
A_ROYAL_SUMMONS = 65508
A_WANDERING_SWORDSMAN = 65509
AYAMES_INVESTIGATION = 65510
AMBUSH_THE_ODA = 65511
ODAS_FORTRESS = 65517
HEAVY_IS_THE_HEAD = 65518
TO_MOMIJIGAOKA = 65542
# Ayame's shrine quests (65511-65515) wait for this record's "field" value to be 1
ASURA_RECORD = 501104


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
