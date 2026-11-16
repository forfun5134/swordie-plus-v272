# [Hyper Blink] What Skills Do You Have?
SPIEGELMANN = 9063175
BOX = 37
GUIDE_UI = 1561
MISSION_UI = 1562
SKILLS = 3
KEY_SETTINGS = 5

sm.closeUI(GUIDE_UI)
sm.closeUI(MISSION_UI)
sm.setSpeakerType(3)
sm.setColor(1)
if step == 2:
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendNext("#face0#Now, let's take these skills out for a spin! #bLevel up#k some skills, then assign them to some #bhotkeys#k!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#If you happened to only allocate your #bSkill Points#k to #rpassive skills#k, try assigning the #b#s80003566:# Hyper Blink: Mystical Power of the Hat#k skill, in the Beginner tab, to a hotkey!")
    if not sm.hyperBlinkCheck(parentID, "quickSlot", False):
        sm.clearUIHighlights()
        sm.openUI(KEY_SETTINGS)
        sm.moveUI(KEY_SETTINGS, 105, 54)
        sm.highlightUI(KEY_SETTINGS, 21, 100, 638, 327)
        sm.highlightUI(KEY_SETTINGS, 566, 570, 637, 591)
        sm.openUI(SKILLS)
        sm.moveUI(SKILLS, 767, 54)
        sm.highlightUI(SKILLS, 11, 30, 400, 53)
        sm.highlightUI(SKILLS, 11, 60, 530, 540)
        sm.openUI(MISSION_UI)
        sm.moveUI(MISSION_UI, 409, 408)
        sm.hyperBlinkGuideWatch(parentID, "quickSlot")
    sm.setQuestEx(parentID, "step", "done")
    sm.clearUIHighlights()
    sm.closeUI(SKILLS)
    sm.closeUI(MISSION_UI)
    sm.openUI(GUIDE_UI)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    sm.sendSay("#face0#Oh, I see you've already put some skills on hotkeys! You're an old pro, eh? On to the next mission!")
    sm.dispose()
sm.setQuestEx(parentID, "step", "done")
sm.closeUI(SKILLS)
sm.closeUI(MISSION_UI)
sm.closeUI(KEY_SETTINGS)
sm.openUI(GUIDE_UI)
sm.hyperBlinkNotice(parentID)
sm.dispose()
