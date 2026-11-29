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
}
A_GREATER_POWER_ENTRY = 27
A_GREATER_POWER = 1466
MEMORY_KEEPER_ROOM = 270010111
WEATHERED_LAND_OF_HAPPINESS = 450001010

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
elif entry in STORIES:
    quest, field, text = STORIES[entry]
    qm = chr.getQuestManager()
    if not qm.hasQuestInProgress(quest) and not qm.hasQuestCompleted(quest):
        sm.setColor(1)
        sm.setParam(BOX_CLOSEABLE)
        if sm.sendAskYesNo(text):
            sm.warp(field, 0)
sm.dispose()
