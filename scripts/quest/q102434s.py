# [Hyper Blink] Stronger With Each Level!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
GUIDE_UI = 1561
MISSION_UI = 1562
SKILLS = 3
CHARACTER_INFO = 1454
STATS = 1455
STATS_PAGE = 1
AP_PAGE = 2

from net.swordie.ms.connection.packet import WvsContext

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Before we begin, do you want to see the mission guide I prepared for you?\r\nIf you select #b#eNo#k#n, you'll proceed with the mission right away!")
sm.startQuest(parentID)
sm.setQuestEx(parentID, "step", "1" if answer else "skip")
if answer:
    for ui in (GUIDE_UI, MISSION_UI, SKILLS):
        sm.closeUI(ui)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Did you know that you can increase your #bstats#k when you #blevel up#k?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Each time you level up, you'll gain #bAbility Points#k--#bAP#k for short.\r\nInvest them in your stats to become stronger!")
sm.setParam(BOX_FLIP)
sm.sendSay("Where can I see my #bstats#k?")
if answer:
    chr.write(WvsContext.characterInfoLocal(STATS_PAGE))
    sm.highlightUI(STATS, 0, 0, 0, 0)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Good question! Just open your #bCharacter Info window (S)#k!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You can spend #bAP#k to increase main stats, such as #bHP, MP, STR, DEX, INT, and LUK#k.")
if answer:
    sm.clearUIHighlights()
    chr.write(WvsContext.characterInfoLocal(AP_PAGE))
    sm.highlightUI(STATS, 475, 76, 624, 170)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#'But choosing can be so hard!' I hear you say. Worry not, you can use the\r\n#bAuto-Assign#k feature!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Click the button to automatically assign your AP to the stats that most benefit your Job.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you want to make it even simpler, toggle on the #bAuto-Assign on Level Up feature#k. Then you won't even need to press the button.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Try out the #bAuto-Assign on Level Up feature#k! Click that toggle!")
if sm.hyperBlinkCheck(parentID, "ap", not answer):
    if answer:
        sm.setQuestEx(parentID, "step", "done")
        sm.clearUIHighlights()
        sm.closeUI(CHARACTER_INFO)
        sm.closeUI(MISSION_UI)
        sm.openUI(GUIDE_UI)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Already using the #bAuto-Assign on Level Up#k, eh? Wonderous! On to the next topic.")
    if answer:
        sm.hyperBlinkNotice(parentID)
sm.dispose()
