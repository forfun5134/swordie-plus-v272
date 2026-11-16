# [Hyper Blink] Use the New Power!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
GUIDE_UI = 1561
MISSION_UI = 1562
SKILLS = 3
HYPER_TAB = 5
HYPER_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-hyper-1-igv"

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#This time, I'll teach you about #bHyper Stats, Hyper Skills, and Transcendant Skills#k!\r\nIf you want to see the tutorial, press #b#eYes#k#n.\r\nTo move on to the next mission, press #b#eNo#k#n!")
sm.startQuest(parentID)
if answer:
    sm.playWebVideoAndWait(HYPER_VIDEO)
sm.setQuestEx(parentID, "step", "1" if answer else "skip")
if answer:
    for ui in (GUIDE_UI, MISSION_UI, SKILLS):
        sm.closeUI(ui)
    sm.openUI(SKILLS)
    sm.moveUI(SKILLS, 411, 50)
    sm.closeUI(SKILLS)
    sm.openUIWithOption(SKILLS, HYPER_TAB)
    sm.highlightUI(SKILLS, 11, 30, 400, 53)
    sm.highlightUI(SKILLS, 11, 60, 530, 540)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Hyper Stats aren't the only thing to unlock at Lv. 140. There are also #bHyper Skills#k. These include enhancements of existing skills and entirely new skills.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0##bHyper Skills#k can be found in the #b'Hyper Skills'#k tab of the Skill window.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0##bHyper Skills#k come in two forms. #bPassive Skills#k empower your existing skills, while #bActive Skills#k are new, and powerful in their own right.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You'll gain a #bPassive Skill Point#k at levels 140, 150, 165, 180, and 190. Meaning you can learn a total of #b5#k skills.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Since you won't be able to learn them all, you'll have to pick which ones are most important. But of course, you can always #breset#k your Passive Skill Points.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You'll gain an #bActive Skill Point#k at levels 140, 160, and 190. Meaning you'll have enough points to unlock all the #bActive Skills#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#These skills are especially powerful tools in your arsenal, so make good use of them!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Go ahead and #blearn all#k of the #bActive Hyper Skills#k! Or rather, learn all those that are currently unlocked.")
if answer:
    if sm.hyperBlinkCheck(parentID, "hyper", False):
        sm.setParam(BOX)
        sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
        sm.sendSay("#face0#Oh? You've already #bmastered#k all of the Active #bHyper Skills#k.\r\nGreat job! Let's move on!")
    sm.hyperBlinkGuideWatch(parentID, "hyper")
if not sm.hyperBlinkCheck(parentID, "hyper"):
    sm.dispose()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Oh? You've already #bmastered#k all of the Active #bHyper Skills#k.\r\nGreat job! Let's move on!")
sm.dispose()
