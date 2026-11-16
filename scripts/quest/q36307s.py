# 36307 The Adventure Begins - Sugar in Lith Harbor: the player picks a job and is sent to its Job Instructor at Lv. 10. The pick is record 1406 (1 Warrior .. 5 Pirate), which the instructors' quests (1401-1405) check at their end; a Dual Blade is sent on to Ryden (Thief of the Shade, 2604).
SUGAR_LITH = 1541002
PATH_RECORD = 1406
STAGE_RECORD = 36300
TARGET_LEVEL = 10
RYDEN_MAP = 103050000
JOBS = ("Warrior", "Magician", "Bowman", "Thief", "Pirate")
JOB_MENU = "#face0#\r\n" + "".join("#L%d#%s#l" % (i, name) for i, name in enumerate(JOBS))
INSTRUCTOR_MAPS = (102000003, 101000003, 100000201, 103000003, 120000101)
GUIDE_SPEAKER = 9010000
GUIDE_DURATION = 6000
GUIDE_EFFECT = "FarmSE.img/boxResult"
GUIDE_TEXT = "#b[Guide] 1st Job Advancement#k\r\n\r\nYou've reached level 10, and are ready for your #b[1st Job Advancement]#k!\r\n\r\nComplete the #r[Job Advancement]#k quest and unlock your 1st job advancement!\r\n "
BOX = 37
SELF = 549
SUGAR = 1541022
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

if chr.getSubJob() == 1:
    sm.setSpeakerID(SUGAR_LITH)
    sm.sendNext("We made it to Victoria Island! Oh, and while you were looking around, a man in black came asking for you. He said his name was #bRyden#k.")
    sm.sendSay("He's waiting in the #bKerning City Back Alley#k. He looked like he had a very secret job in mind for you...")
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
    if sm.sendAskYesNo("Want me to show you the way to Ryden?"):
        sm.warp(RYDEN_MAP, 0)
    else:
        sm.sendNext("Okay! He's in the back alley of #bKerning City#k. Good luck, #h0#!")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendNext("#face0##h0#! Is your mind all made up? Have you picked a job?")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
choice = sm.sendNext(JOB_MENU)
sm.setQuestEx(parentID, "menu", JOBS[choice])
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
if not sm.sendAskYesNo("#face0#%s! Right?" % JOBS[choice]):
    sm.sendNext("#face0#Oh, then what do you want to be?")
    sm.setParam(SELF)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    choice = sm.sendNext(JOB_MENU)
    sm.setQuestEx(parentID, "menu", JOBS[choice])
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendNext("#face1#That job would suit you really well. All right, let me send you to the right Job Instructor.")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Should I go there now? Or should I try to find out more about the maple leaf first?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendSay("#face0#You should go through your Job Advancement first. Then we'll see what we can find out.")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face1#Okay. Are you not coming along, though?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendSay("#face0#I have to be someplace. Don't worry, though. You can train without me!")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face1#By myself?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendSay("#face0#You'll be fine. And I'll see you soon.")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#...All right.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.sendSay("#face1#Cool! Next time we meet up, we'll be all trained and everything!")
if chr.getLevel() < TARGET_LEVEL:
    sm.addLevel(TARGET_LEVEL - chr.getLevel())
sm.createQuestWithQRValue(PATH_RECORD, str(choice + 1))
sm.startQuest(parentID)
sm.setQuestEx(STAGE_RECORD, "02", "h0")
sm.completeQuest(parentID)
sm.addPopUpSay(GUIDE_SPEAKER, GUIDE_DURATION, GUIDE_TEXT, GUIDE_EFFECT)
sm.warp(INSTRUCTOR_MAPS[choice])
sm.dispose()
