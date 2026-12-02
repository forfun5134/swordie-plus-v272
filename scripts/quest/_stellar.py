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
    # pages 4 and on: as on GMS
    (59709, "Page 4 - Lost Animals", [
        "There's been a huge development in my case!",
        "According to Mrs. Ming Ming's information, there's a person in Perion selling rare animals.",
        "Is that person going to sell Tutu? (sobs)",
        "There's also someone in Henesys whose turtle was stolen. My detective-senses are tingling!",
        "I have to talk to Maya right away!",
    ]),
    # a ("chase", text) line is Chase thinking in a dialogue box over the page, not a monologue line
    (59713, "Pg. 5 - New Partners", [
        "I've got partners! Any detective worth her salt needs good partners!",
        "Today, Agent Swiftblade and Agent White Fan signed on to the Chase Detective Agency!",
        ("chase", "Hayato and Kanna lost their turtle friend Nenne... I've got to help them!"),
        ("chase", "Nenne and Tutu could be together!"),
        "But... where do we go from here? I should ask Kanna!",
    ]),
    (59715, "Pg. 6 - The Perion Predicament", [
        "Yes-yes-yes! We're on our way to interrogate the suspicious animal merchant in Perion!",
        "Agent White Fan is already proving her worth as a partner! Now to find the merchant.",
    ]),
]
# Pg. 7 on: the pages live in files by chapter group (p3 to p7), which appends (quest, title, lines) to DIARY_PAGES in
# story order. A missing file just means those pages aren't written yet.
for _part in ("p3", "p4", "p5", "p6", "p7"):
    try:
        execfile("scripts/quest/_stellar_pages_%s.py" % _part)
    except IOError:
        pass
HAYATO = 9400032
KANNA = 9400033
JETT = 9400034
ZEN = 9400035
TUTU = 9400036
NENNE = 9400037
HAKU = 9400040
YUKIMORI = 9400049
MAYA = 1012101


def actor(npc, x, y):
    """Spawns a scene NPC (sendNpcController) and plays its summon action; returns the object id."""
    obj = sm.sendNpcController(npc, x, y)
    sm.showNpcSpecialActionByObjectId(obj, "summon", 0)
    return obj


def openScene():
    sm.lockInGameUI(True, False)
    sm.hideUser(True)


def closeScene(actors, nextMap=None):
    """Ends a scene map: removes its actors, then warps to the next scene map or back where the page was read."""
    sm.hideUser(False)
    sm.lockInGameUI(False, True)
    for obj in actors:
        sm.sendNpcController(obj, False)
    sm.warp(nextMap if nextMap else returnMapOf(LEAFRE_FOREST_MAP))
    sm.dispose()


def party(xs, heroX, y):
    """Zen, Hayato, Kanna, Haku and Jett at xs, and Chase where the player stood (heroX); returns the object ids."""
    sm.teleportInField(heroX, y)
    actors = [actor(npc, x, y) for npc, x in zip((ZEN, HAYATO, KANNA, HAKU, JETT), xs)]
    return actors + [actor(CHASE, heroX, y)]


def clearPage(questId, step, exp=PAGE_REWARD_EXP):
    """A scene quest's end: completes it, records the case step and shows the stage clear EXP window."""
    sm.completeQuestNoCheck(questId)
    sm.setQuestEx(CASE_PROGRESS, str(step), "1")
    sm.showClearStageExpWindow(exp)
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
    # The stored field can be absent or malformed on older characters. Never
    # throw from the quest's exit dialogue or send the player to a nonexistent map.
    from net.swordie.ms.loaders import FieldData
    value = sm.getQRValue(RETURN_MAP_RECORD)
    try:
        field_id = int(value) if value else 0
    except (TypeError, ValueError):
        field_id = 0
    if field_id <= 0 or field_id in (867111000, 867111001, 867111002, 867111003,
                                    867111004, 867111005):
        return fallback
    return field_id if FieldData.getFieldInfoById(field_id) is not None else fallback


def stranded():
    """A scene map entered with none of its scenes in progress (a relog, or the client completing a fight quest on its
    own): the ISS Pillager rooms have no portal out, so send the player back where the diary was read."""
    sm.warp(returnMapOf(LEAFRE_FOREST_MAP))
    sm.dispose()


def rememberReturnMap():
    # Re-entering a diary scene must not replace the real return field with
    # another instance map; scene completion should always lead back outside.
    current = sm.getFieldID()
    if 867111000 <= current <= 867111099:
        return
    sm.createQuestWithQRValue(RETURN_MAP_RECORD, str(current), False)


# server-only (not in Quest.wz): "<quest>;<scene map>" of the last scene a quest start opened. Not 59747: upstream's
# Where's Tutu? fliers complete 59747 to 59749 as GMS's flier records.
SCENE_RECORD = 59762
# collect quests stay in progress after their start scene on purpose: nothing to go back to
COLLECT_QUESTS = (59714, 59718, 59719, 59723)


def startScene(sceneMap):
    rememberReturnMap()
    sm.createQuestWithQRValue(SCENE_RECORD, "%d;%d" % (parentID, sceneMap), False)
    sm.warp(sceneMap)


def unfinishedScene():
    """@return (quest, scene map) of a scene quest still in progress (the player died or left mid-scene), or None"""
    value = sm.getQRValue(SCENE_RECORD)
    if not value or ";" not in value:
        return None
    quest, sceneMap = [int(part) for part in value.split(";")]
    if quest in COLLECT_QUESTS or not sm.hasQuest(quest):
        return None
    return quest, sceneMap


def finishPage(questId, step, exp):
    sm.startQuest(questId)
    sm.completeQuestNoRewards(questId)
    sm.setQuestEx(CASE_PROGRESS, str(step), "1")
    sm.showClearStageExpWindow(exp)


def diaryMonologue(pageQuest, day, lines=None, header=None):
    """Plays a diary page: its lines from DIARY_PAGES, or `lines` given by the page's own script, under the header
    "[Case Diary: Day <day>]" or `header`."""
    if lines is None:
        lines = [page for page in DIARY_PAGES if page[0] == pageQuest][0][2]
    # the client answers delays and monologue lines only in direction mode; without it the page hangs dimmed
    sm.lockInGameUI(True, False)
    sm.blind(True, DIARY_BLIND_ALPHA, 0, 0, 0, DIARY_BLIND_MS)
    sm.sendDelay(2200)
    sm.sayMonologue(header if header else "[Case Diary: Day %d]" % day, False)
    lastWasBox = False
    for index, text in enumerate(lines):
        if isinstance(text, tuple):
            thought(text[1], not lastWasBox)
            lastWasBox = True
            continue
        lastWasBox = False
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
    sm.lockInGameUI(False, True)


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
