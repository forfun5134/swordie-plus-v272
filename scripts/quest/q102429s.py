# [Hyper Blink] Potions Are Essential!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
POWER_ELIXIR = 2000068
POWER_ELIXIRS = 1000
GUIDE_UI = 1561
MISSION_UI = 1562
INVENTORY = 0
SKILLS = 3
SKILL_EX = 32
SKILL_ZERO = 162
USE_TAB = 2

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Before we begin, do you want to see the mission guide I prepared for you?\r\nIf you select #b#eNo#k#n, you'll proceed with the mission right away!")
sm.giveItem(POWER_ELIXIR, POWER_ELIXIRS)
sm.startQuest(parentID)
sm.setQuestEx(parentID, "step", "1" if answer else "skip")
if answer:
    for ui in (GUIDE_UI, MISSION_UI, SKILL_ZERO, SKILL_EX, SKILLS, INVENTORY):
        sm.closeUI(ui)
chr.damage(chr.getHP() // 2)
sm.setParam(BOX_FLIP)
sm.sendNext("I didn't do anything, but my HP decreased!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#I reduced your HP slightly to give you my mission! Don't worry too much!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#In your bag, you'll find #b#i2000068:# #t2000068:# x1,000#k.\r\n\r\nIt's a very potent potion known as a Power Elixir!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Use the potion I gave you to replenish your HP!\r\nOnce you use it, you'll realize its value!")
if answer:
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 221, 318)
    sm.openUIWithOption(INVENTORY, USE_TAB, 0)
    sm.moveUI(INVENTORY, 562, 100)
    sm.highlightUI(INVENTORY, 20, 94, 221, 472)
    sm.hyperBlinkGuideWatch(parentID, "potion")
sm.dispose()
