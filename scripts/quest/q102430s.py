# [Hyper Blink] What Skills Do You Have?
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
GUIDE_UI = 1561
MISSION_UI = 1562
SKILLS = 3
SKILL_EX = 32
SKILL_ZERO = 162
MYSTICAL_POWER_OF_THE_HAT = 80003566
SKILL_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-skill-igv"

sm.setSpeakerType(3)
sm.setColor(1)
sm.setQuestEx(parentID, "job", "0")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Before we begin, do you want to see the mission guide I prepared for you?\r\nIf you select #b#eNo#k#n, you'll proceed with the mission right away!")
if not chr.hasSkill(MYSTICAL_POWER_OF_THE_HAT):
    sm.giveSkill(MYSTICAL_POWER_OF_THE_HAT, 1, 1)
sm.startQuest(parentID)
if answer:
    sm.playWebVideoAndWait(SKILL_VIDEO)
sm.setQuestEx(parentID, {"job": "0", "step": "1" if answer else "skip"})
if answer:
    for ui in (GUIDE_UI, MISSION_UI, SKILL_ZERO, SKILL_EX, SKILLS):
        sm.closeUI(ui)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Once you've finished your Job Advancement, you'll be able to use skills, which are unique to each Job.")
if answer:
    sm.closeUI(SKILLS)
    sm.openUI(SKILLS)
    sm.moveUI(SKILLS, 411, 50)
    sm.closeUI(SKILLS)
    sm.openUIWithOption(SKILLS, 1)
    sm.highlightUI(SKILLS, 0, 0, 0, 0)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You can view your skills in the #bSkill window (K)#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Click the tabs at the top to see skills for each Job Advancement.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Skills mainly come in two types: #bactive#k and #bpassive#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0##bActive skills#k must be activated manually. Assign acitve skills to your hotkeys so you can use them whenever you'd like.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0##bPassive skills#k apply their effects immediately once leveled up.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#To level up skills, you'll need #bSkill Points#k, found at the top right of the Skill window.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Use them to level up and improve your skills!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#You'll earn Skill Points each time you level up your character.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Clicking #bAuto-Assign#k in the Skill window will assign #ball of your available SP at once#k to level up your skills.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you #bAuto-Assign upon Level Up#k enabled you'll #bautomatically assign your SP to recommended skills#k whenever you level up. Give it a try!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Either #benable Auto-Assign upon Level Up#k, or use all of your available Skill Points to level up your #b1st Job skills#k.")
if answer:
    sm.clearUIHighlights()
    sm.highlightUI(SKILLS, 11, 30, 400, 53)
    sm.highlightUI(SKILLS, 11, 60, 530, 540)
    if sm.hyperBlinkCheck(parentID, "sp", False):
        sm.setParam(BOX)
        sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
        sm.sendSay("#face0#Oh, you already assigned your Skill Points or enabled #bAuto-Assign upon Level Up#k!\r\nWell done! Let's move right along then.")
    sm.uiGuideWatch(parentID, "sp", "1")
    sm.hyperBlinkGuideWatch(parentID, "sp")
if not sm.hyperBlinkCheck(parentID, "sp"):
    sm.dispose()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Oh, you already assigned your Skill Points or enabled #bAuto-Assign upon Level Up#k!\r\nWell done! Let's move right along then.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#Now, let's take these skills out for a spin! #bLevel up#k some skills, then assign them to some #bhotkeys#k!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you happened to only allocate your #bSkill Points#k to #rpassive skills#k, try assigning the #b#s80003566:# Hyper Blink: Mystical Power of the Hat#k skill, in the Beginner tab, to a hotkey!")
if not sm.hyperBlinkCheck(parentID, "quickSlot"):
    sm.dispose()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Oh, I see you've already put some skills on hotkeys! You're an old pro, eh? On to the next mission!")
sm.dispose()
