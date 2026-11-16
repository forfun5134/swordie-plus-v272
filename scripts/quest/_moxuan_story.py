# Mo Xuan's story (Lv 1-30, Hejin and Xuanshan School, quests 65920-65944): shared by its field and quest scripts (execfile).

BOX = 37
BOX_CLOSEABLE = 36
MO_XUAN = 9401275
FENG = 9401278
SHANG_XUAN = 9401282
YUN_WU = 9401279
JU_JI = 9401295
HEJIN_LOCAL = 9401298
SHI_ZHENG = 9401297
XUANSHAN_DISCIPLE = 9401303
JUNIOR_DISCIPLE = 9401306
HEJIN = 875003000
XUANSHAN_SCHOOL = 875003001
XUANSHAN_TOWN = 875000000
HEJIN_DOCKS = 875001001
BEGINNER_JOB = 17000
TUTORIAL_LEVEL = 30
FIRST_QUEST = 65920
LAST_QUEST = 65944
STUDENT_OF_XUANSHAN = 65992
WU_SHEN_REBORN = 65993
VOICE = "VoiceWz2.img/Mukhyun/A/Male/"


def line(who, text, first=False, voice=0, param=BOX):
    sm.setSpeakerType(3)
    sm.setParam(param)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(who)
    if voice:
        sm.playExclSoundWithDownBGM(voice if isinstance(voice, str) else VOICE + str(voice), 100)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def ask(who, text, param=BOX_CLOSEABLE):
    sm.setSpeakerType(3)
    sm.setParam(param)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(who)
    return sm.sendAskAccept2(text)
TRAINING_DUMMY = 9401366
XIAO_XIAO = 9401277
WORN_BRACE_BAND = 1352860
VITALITY_PILL = 2000056
MIND_PILL = 2000057


def scene_npcs(placements):
    spawned = []
    for template, x in placements:
        npc = sm.sendNpcController(template, x, 330)
        sm.showNpcSpecialActionByObjectId(npc, "summon", 0)
        spawned.append(npc)
    return spawned


def release_npcs(spawned):
    for npc in spawned:
        sm.sendNpcController(npc, False)



import time

QUEST_MAP_SECONDS = 600
CLEAR_SOUND = "Party1/Clear"
POPUP_MS = 3000


def clock_left(quest, carry):
    now = int(time.time())
    if carry:
        left = int(sm.getQuestEx(quest, "clockEnd") or 0) - now
        if left > 0:
            return left
    sm.setQuestEx(quest, "clockEnd", str(now + QUEST_MAP_SECONDS))
    return QUEST_MAP_SECONDS


def open_quest_map(quest, mobs, popups, carry=False):
    sm.createClock(clock_left(quest, carry))
    for template, x, y in mobs:
        sm.spawnMob(template, x, y, False)
    for speaker, text in popups:
        sm.addPopUpSay(speaker, POPUP_MS, text, "")


def wait_until_cleared(count):
    for _ in range(count):
        sm.waitForMobDeath()
