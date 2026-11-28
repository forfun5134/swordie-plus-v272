# Lethe's story (quests 37226, 37227, 37231, 37235 and their scenes): shared by its quest, field and portal scripts (execfile).

execfile("scripts/quest/_dialogue.py")

from net.swordie.ms.connection.packet import NpcPool
from net.swordie.ms.connection.packet.field import ScenePacket

FEMALE = 1
LETHE_FEMALE = 3007120
LETHE_MALE = 3007121
MALE_OBJECT = "male"
HAEZEL = 3007122
FEL = 3007123
SLAYER = 3007124
LANCER = 3007125
WARDEN = 3007126
EXPLORER = 3007127
ODD_HALFLINGER = 3007128
SWEET_HALFLINGER = 3007129
SHY_HALFLINGER = 3007130
NEARSIGHTED_HALFLINGER = 3007131
LARGE_HALFLINGER = 3007141
SWEET_HALFLINGER_2 = 3007142
SHY_HALFLINGER_2 = 3007143
NEARSIGHTED_HALFLINGER_2 = 3007144
AZRATH = 3007135
HAEZEL_NPC = 3007112
EXPLORER_NPC = 3007116
KRIEL = 2012011

HINT_RECORD = 37210
SPEAKER_THOUGHT = 8

HENESYS = 100000000
ORBIS = 200000000
LEAFRE = 240000000
NAMELESS_TOWN = 450001000

SAY_PARAM = BOX_CLOSEABLE


def female():
    player = globals().get("chr")
    avatar = player.getAvatarData() if hasattr(player, "getAvatarData") else None
    look = avatar.getAvatarLook() if avatar is not None else None
    return look is not None and look.getGender() == FEMALE


def lethe():
    return LETHE_FEMALE if female() else LETHE_MALE


def show_gender_object():
    sm.setMapTaggedObjectSmoothVisible(MALE_OBJECT, not female(), 0, 0)


def say(inner, text, first=False):
    sm.setSpeakerType(SPEAKER_BOX)
    sm.setParam(SAY_PARAM)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(inner)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def line(inner, key, text, first=False):
    voice(key)
    say(inner, text, first)


def ask(npc, inner, text):
    sm.setSpeakerType(SPEAKER_NPC)
    sm.setSpeakerID(npc)
    sm.setParam(SAY_PARAM)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(inner)
    return sm.sendAskYesNo(text)


def scene_start():
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.blind(True, 255, 0, 0, 0, 0, 2)
    sm.blind(False, 0, 0, 0, 0, 1000)


def scene_end():
    sm.blind(True, 255, 0, 0, 0, 500, 2)
    sm.lockInGameUI(False, True)


def return_map(quest):
    back = sm.getQuestEx(quest, "returnMap")
    return int(back) if back.isdigit() else HENESYS


def go_back(quest):
    sm.warp(*spawn_point(return_map(quest)))


def spawn_point(field_id):
    import random
    from net.swordie.ms.loaders import FieldData
    info = FieldData.getFieldInfoById(field_id)
    points = [p.getId() for p in info.getPortals() if p.getName() == "sp"] if info else []
    return field_id, random.choice(points) if points else 0


def set_hints(*pairs):
    from java.util import LinkedHashMap
    hints = LinkedHashMap()
    for key, value in pairs:
        hints.put(key, value)
    sm.setQuestEx(HINT_RECORD, hints)


def give_once(item):
    if not sm.hasItem(item) and not sm.isEquipped(item):
        sm.giveItem(item)


def voice(key):
    gender = "female" if female() else "male"
    sm.playExclSoundWithDownBGM("Voice19.img/lethe/%s/%s" % (gender, key), 100)


SCENE_WALK_SPEED = 100
NO_EFFECT_NPC = -2


def scene_open(x, y, face_left, skip=True):
    sm.lockInGameUI(True, False, skip)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.teleportInScene(x, y)
    sm.forcedFlip(face_left)
    chr.write(ScenePacket.moveSpeed(SCENE_WALK_SPEED))


def npc_action(oid, action):
    chr.write(NpcPool.npcSetSpecialAction(oid, action, 0, False))


def summon_npc(template, x, y, face_left=True):
    oid = sm.sendNpcController(template, x, y, face_left)
    npc_action(oid, "summon")
    return oid


def scene_effect(path, x=0, y=0):
    sm.showEffect(path, 0, x, y, 0, NO_EFFECT_NPC, True, 0)


def floating(sway, speed, time_ms=0):
    chr.write(ScenePacket.fieldFloating(chr.getFieldID(), sway, sway, speed, True, time_ms))


def mark_talk(quest, mark):
    done = [m for m in (sm.getQuestEx(quest, "NpcSpeech") or "").split("/") if m]
    if mark not in done:
        done.append(mark)
    sm.setQuestEx(quest, "talk", "1")
    sm.setQuestEx(quest, "NpcSpeech", "/".join(done))
