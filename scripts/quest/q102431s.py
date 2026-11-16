# [Hyper Blink] Allies Have Your Back
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
HAT_AURA = 1803048
SNAIL = 5002680
PET_FOOD = 2120000
PET_FOODS = 500
GUIDE_UI = 1561
MISSION_UI = 1562
INVENTORY = 0
EQUIPMENT = 1
SKILLS = 3
SKILL_EX = 32
SKILL_ZERO = 162
CASH_TAB = 5
PET_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-pet-igv"

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Before we begin, do you want to see the mission guide I prepared for you?\r\nIf you select #b#eNo#k#n, you'll proceed with the mission right away!")
sm.giveItem(HAT_AURA, 1)
sm.giveItem(SNAIL, 1)
sm.giveItem(PET_FOOD, PET_FOODS)
sm.startQuest(parentID)
if answer:
    sm.playWebVideoAndWait(PET_VIDEO)
    sm.setQuestEx(parentID, "step", "1")
    for ui in (GUIDE_UI, MISSION_UI, SKILL_ZERO, SKILL_EX, SKILLS):
        sm.closeUI(ui)
    sm.setParam(BOX_FLIP)
    sm.sendNext("Spiegelmann, what is this #i5002680:# #b#t5002680:##k?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Wouldn't it be nice to have a traveling companion?\r\nWe call those little ones #bpets#k!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Pets are not just adorable little friends, they can help you in many ways!")
    sm.openUIWithOption(INVENTORY, CASH_TAB, 0)
    sm.moveUI(INVENTORY, 562, 50)
    sm.highlightUI(INVENTORY, 0, 0, 0, 0)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Open the Cash tab and double-click the #i5002680:# #t5002680:# pet to equip it.")
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 400, 438)
    sm.openUIWithOption(EQUIPMENT, 1)
    sm.moveUI(EQUIPMENT, 380, 155)
    sm.moveUI(INVENTORY, 800, 100)
    sm.clearUIHighlights()
    sm.highlightUI(INVENTORY, 20, 94, 221, 472)
    sm.highlightUI(EQUIPMENT, 13, 60, 353, 264)
    sm.hyperBlinkCheck(parentID, "petEquip", False)
    sm.hyperBlinkGuideWatch(parentID, "petEquip")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Aha! I see you're already knowledgeable about #bpets#k!\r\nGo ahead and proceed with the next mission right away.")
sm.setQuestEx(parentID, "step", "skip")
sm.openUI(MISSION_UI)
sm.moveUI(MISSION_UI, 30, 150)
sm.hyperBlinkCheck(parentID, "petEquip")
sm.dispose()
