# Spiegelette's Hyper Blink Tutorial window (UI 1802): her greeting, and an entry's Details
from net.swordie.ms.client.character import HyperBlinkTutorial

SPIEGELETTE = 9063744
PARAM_GREETING = 4
BOX_CLOSEABLE = 36
TUTORIAL_RECORD = 102619
SEEN = "2"
VIDEO_PROMPT = "\r\n#r* Press 'Yes' to play the tutorial video."
VIDEO_URL = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-%s-igv"

TUTORIALS = {
    1: ("m2", "#face0#By completing your 5th Job Advancement, you gain access to the #bV Matrix#k.\r\nWould you like to view the V Matrix #btutorial#k?", "v-matrix"),
    3: ("m4", "#face0#Let me tell you about the benefits of #bHyper Burning MAX#k.\r\nWould you like to view the Hyper Burning MAX #btutorial#k?", "hyper-burning-max"),
    4: ("m5", "#face0#By completing the Vanishing Journey quest, you gain access to #bArcane Symbols#k.\r\nWould you like to view the #btutorial#k?", "arcane-force"),
    5: ("m6", "#face0#Let me tell you about how you can use the #bPlanner#k to keep track of content. Would you like to view the #btutorial#k?", "scheduler"),
    6: ("m7", "#face0#By reaching Lv. 200, you can now access the #bItem Burning Plus#k event.\r\nWould you like to view the #btutorial#k?", "item-burning"),
    9: ("m10", "#face0#Let me tell you about #bMonster Park#k, where you can earn tons of EXP.\r\nWould you like to view the Monster Park #btutorial#k?", "monster-park"),
}
A_GREATER_POWER_ENTRY = 27
A_GREATER_POWER = 1466
MEMORY_KEEPER_ROOM = 270010111
WEATHERED_LAND_OF_HAPPINESS = 450001010

YUM_YUM_ENTRY = 10
CHU_CHU_START = 34200
CHU_CHU_END = 34218
CHU_CHU_ENTRANCE = 450002021
CHU_CHU_VILLAGE = 450002000
YUM_YUM_START = 37701
YUM_YUM_ENTER = 37702
YUM_YUM_TOWN_QUEST = 37707
YUM_YUM_END = 37726
BACK_OF_SKYWHALE = 450002025
MUSHBUD_FOREST = 450015020
YUM_YUM_VILLAGE = 450015060

STORIES = {
    2: (34120, 450001000, "#face0#It doesn't look like you've started the #rVanishing Journey#k quest yet.\r\nDo you want to go to #bKao#k and start the story now?"),
}

# only HyperBlinkTutorial starts this, with action and entry; started bare it just closes
try:
    action
except NameError:
    action = entry = None

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
if action == "greet":
    sm.setParam(PARAM_GREETING)
    sm.sendSayOkay("Greetings! Starting now, I shall be the guide for your journey!\r\n\r\nThe #b#eHyper Blink event#n#k,\r\nprovides tutorials to help you learn the ins and outs of leveling up, story content, and more!\r\nAs a bonus, you'll also get the The #b#e#s80000937# Hyper Blink: Spiegelette's Spirit#k#n skill that will help you quickly reach Lv. 260.\r\n\r\n#r* The Hyper Blink: Spiegelette's Spirit skill lasts until " + HyperBlinkTutorial.spiritEndText() + " and will disappear once you reach Lv. 260.")
elif entry in TUTORIALS:
    key, text, video = TUTORIALS[entry]
    sm.setColor(1)
    sm.setParam(BOX_CLOSEABLE)
    if sm.sendAskYesNo(text + VIDEO_PROMPT):
        sm.playWebVideoAndWait(VIDEO_URL % video)
        sm.setQuestEx(TUTORIAL_RECORD, key, SEEN)
elif entry == A_GREATER_POWER_ENTRY:
    qm = chr.getQuestManager()
    if not qm.hasQuestCompleted(A_GREATER_POWER):
        sm.setColor(1)
        sm.setParam(BOX_CLOSEABLE)
        if not qm.hasQuestInProgress(A_GREATER_POWER):
            if sm.sendAskYesNo("#face0#It doesn't look like you've started the #rA Greater Power#k quest yet.\r\nDo you want to go to the #bMemory Keeper#k and start the quest now?"):
                sm.warp(MEMORY_KEEPER_ROOM, 0)
        elif qm.isComplete(A_GREATER_POWER):
            if sm.sendAskYesNo("#face0#You've met the requirements for #rA Greater Power#k!\r\nDo you want to go to the #bMemory Keeper#k and complete the quest now?"):
                sm.warp(MEMORY_KEEPER_ROOM, 0)
        else:
            if sm.sendAskYesNo("#face0#You're currently working on the #rA Greater Power#k quest. Defeat 1 #bHappy Erda#k beyond the Gate of the Present, then return to the #bMemory Keeper#k.\r\nDo you want to go to #bWeathered Land of Happiness#k now?"):
                sm.warp(WEATHERED_LAND_OF_HAPPINESS, 0)
elif entry == YUM_YUM_ENTRY:
    qm = chr.getQuestManager()
    if not qm.hasQuestCompleted(YUM_YUM_END):
        sm.setColor(1)
        sm.setParam(BOX_CLOSEABLE)
        if not qm.hasQuestCompleted(CHU_CHU_END):
            if sm.sendAskYesNo("#face0#You need to complete the #rChu Chu Island#k story quests before you can start #rYum Yum Island#k.\r\nDo you want to go to #bChu Chu Island#k now?"):
                target = CHU_CHU_VILLAGE if qm.hasQuestInProgress(CHU_CHU_START) or qm.hasQuestCompleted(CHU_CHU_START) else CHU_CHU_ENTRANCE
                sm.warp(target, 0)
        elif not qm.hasQuestInProgress(YUM_YUM_START) and not qm.hasQuestCompleted(YUM_YUM_START):
            if sm.sendAskYesNo("#face0#It doesn't look like you've started the #rYum Yum Island#k quest yet.\r\nDo you want to go to #bChief Lyon#k and start the story now?"):
                sm.warp(BACK_OF_SKYWHALE, 0)
        elif not qm.hasQuestCompleted(YUM_YUM_ENTER):
            if sm.sendAskYesNo("#face0#You're currently working on the #rYum Yum Island#k story quests.\r\nDo you want to go to #bChief Lyon#k at #bBack of Skywhale#k now?"):
                sm.warp(BACK_OF_SKYWHALE, 0)
        elif not qm.hasQuestCompleted(YUM_YUM_TOWN_QUEST):
            if sm.sendAskYesNo("#face0#You're currently working on the #rYum Yum Island#k story quests.\r\nDo you want to go to #bMushbud Forest 1#k now?"):
                sm.warp(MUSHBUD_FOREST, 0)
        else:
            if sm.sendAskYesNo("#face0#You're currently working on the #rYum Yum Island#k story quests.\r\nDo you want to go to #bYum Yum Village#k now?"):
                sm.warp(YUM_YUM_VILLAGE, 0)
elif entry in STORIES:
    quest, field, text = STORIES[entry]
    qm = chr.getQuestManager()
    if not qm.hasQuestInProgress(quest) and not qm.hasQuestCompleted(quest):
        sm.setColor(1)
        sm.setParam(BOX_CLOSEABLE)
        if sm.sendAskYesNo(text):
            sm.warp(field, 0)
sm.dispose()
