# [Hyper Blink] Allies Have Your Back
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
MISSION_UI = 1562
PET_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-pet-igv"

sm.setSpeakerType(3)
sm.setColor(1)
if sm.getQuestEx(parentID, "petBuff") != "1" or sm.getQuestEx(parentID, "petPotion") != "1":
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendNext("#face0#You haven't set up any potions or buff skills to be used automatically yet.\r\nEquip the #b#i2000068:# #t2000068:##k as a potion to be used automatically,\r\nand the #bHyper Blink: Mystical Power of the Hat#k skill as an automatic buff skill.")
if sm.getQuestEx(parentID, "petFood") != "1":
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Hm! You still haven't fed your pet. Don't keep it starving; use the Pet Food to feed it!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Would you like to watch the tutorial video again?\r\nSelect #b#eYes#k#n to view the guide,\r\nor #b#eNo#k#n to continue with the mission!")
if answer:
    sm.closeUI(MISSION_UI)
    sm.playWebVideoAndWait(PET_VIDEO)
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 30, 150)
sm.dispose()
