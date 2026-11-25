# Stellar Detectives story (quests 59700-59708, 59743): shared by its quest and field scripts (execfile).

execfile("scripts/quest/_dialogue.py")

CHASE = 9400031
GRENDEL = 1032001
PLAYER = 0
RETURN_MAP_RECORD = 59744
CASE_PROGRESS = 59761
WHERES_TUTU = 59704
FLIER_RECORD = 59746
FLIERS = 3
LIBRARY_MAP = 101000003
ELLINIA_MAP = 101000000
LEAFRE_FOREST_MAP = 240010000
FIRST_PAGE_REWARD_EXP = 196500
PAGE_REWARD_EXP = 201500
SCENE_FADE_MS = 500
SCENE_FADE_IN_MS = 1000
SCENE_BEAT_MS = 1200
SCENE_PAUSE_MS = 2400
DIARY_BLIND_ALPHA = 200
DIARY_BLIND_MS = 1000
DIARY_THOUGHT_PARAM = 5
DIARY_PAGES = [
    (59703, "Page 1 - The Case of the Curious Croaker", [
        "The Case of the Curious Croaker",
        "The villagers saw bad people kidnap Tutu!",
        "A good gumshoe follows the clues to her quarry! A witness reports our mysterious meanies fled in the direction of Victoria Island. I know just where to begin my investigation!",
    ]),
    (59705, "Page 2 - Hopping Around Henesys", [
        "It's been a while, but no one's responded to my fliers.",
        "Don't worry Tutu! I'm not giving up. And you know why?",
        "Because sheee's the greatest gumshoe in the whoooole Maple-y Wooorld. Yes, Detective Chase is on the case, your life's as good as saaaaaved!",
        "When no informants step forward, it's time for some legwork!",
    ]),
    (59707, "Page 3 - A Monster Mystery", [
        "I investigated the monsters like Chief Stan asked. Mostly they were acting like monsters usually did, but a few did seem meaner than usual.",
        "Using my keen detective senses, I noticed that the mean monsters had tiny jewel pieces sticking out of their bodies. What does it all mean?",
        "I hope Toots is okay!",
        "The Chief said Mrs. Ming Ming knows something about a lost animal. I've got to look into it right away!",
    ]),
]
CASE_DIARY_INTRO = "Judging from the pages you've collected so far, this looks like a detective's casebook. That is, if detectives mostly wrote in colored crayon."
DIARY_THOUGHT_LINE = (59707, 1)


def scene(speaker, text, first=False):
    sm.setSpeakerType(SPEAKER_BOX)
    sm.setColor(1)
    if speaker == PLAYER:
        sm.setParam(BOX_FLIP)
        sm.setInnerOverrideSpeakerTemplateID(0)
    else:
        sm.setParam(BOX)
        sm.setInnerOverrideSpeakerTemplateID(speaker)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def chase(text, first=False, param=BOX_FLIP):
    setSpeaker(SPEAKER_NPC, CHASE, param, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def chaseMenu(text):
    setSpeaker(SPEAKER_NPC, CHASE, BOX_THOUGHT, 1)
    return sm.sendSay(text)


def returnMapOf(fallback):
    value = sm.getQRValue(RETURN_MAP_RECORD)
    return int(value) if value else fallback


def rememberReturnMap():
    sm.createQuestWithQRValue(RETURN_MAP_RECORD, str(sm.getFieldID()), False)


def startScene(sceneMap):
    rememberReturnMap()
    sm.warp(sceneMap)


def finishPage(questId, step, exp):
    sm.startQuest(questId)
    sm.completeQuestNoRewards(questId)
    sm.setQuestEx(CASE_PROGRESS, str(step), "1")
    sm.showClearStageExpWindow(exp)


def diaryMonologue(pageQuest, day):
    lines = [page for page in DIARY_PAGES if page[0] == pageQuest][0][2]
    sm.blind(True, DIARY_BLIND_ALPHA, 0, 0, 0, DIARY_BLIND_MS)
    sm.sendDelay(2200)
    sm.sayMonologue("[Case Diary: Day %d]" % day, False)
    for index, text in enumerate(lines):
        if (pageQuest, index) == DIARY_THOUGHT_LINE:
            thought(text, True)
        else:
            sm.sayMonologue(text, index == len(lines) - 1)
    sm.sendDelay(SCENE_BEAT_MS)


def thought(text, first=False, color=1):
    sm.setSpeakerType(SPEAKER_BOX)
    sm.setParam(DIARY_THOUGHT_PARAM)
    sm.setColor(color)
    sm.setInnerOverrideSpeakerTemplateID(CHASE)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def closeDiary():
    sm.sendDelay(2200)
    sm.blind(False, 0, 0, 0, 0, DIARY_BLIND_MS)


def readDiary():
    return chaseMenu("Read the diary?\r\n\r\n#b#L0#Yes.#l\r\n\r\n#L1#Maybe later.#l") == 0


def readNextPage():
    return chaseMenu("Grendel the Really Old said I just have to open to the page I want to fill in... Let's inspect the next page.\r\n\r\n#b#L0#1. Read it now.#l\r\n\r\n#L1#2. Read it later.#l") == 0


def postFlier(number):
    if sm.hasQuest(WHERES_TUTU):
        key = "chk%d" % number
        if sm.getQuestEx(FLIER_RECORD, key) != "1":
            sm.setQuestEx(FLIER_RECORD, key, "1")
        sm.completeQuestNoRewards(FLIER_RECORD + number)


def allFliersPosted():
    return all(sm.getQuestEx(FLIER_RECORD, "chk%d" % number) == "1" for number in range(1, FLIERS + 1))
