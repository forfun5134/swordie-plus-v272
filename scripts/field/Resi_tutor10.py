MAPLE_ADMINISTRATOR = 2007
JUN = 2159000
ULRIKA = 2159001
VON = 2159002
CUTIE = 2159013
FATTIE = 2159014
BOX_FLIP = 57
BOX = 37
SKIP_QUESTS = (23000, 23001, 23002, 23003, 23004, 23005, 23010)
SECRET_PLAZA = 310010000
TARGET_LEVEL = 10
NEGLECTED_ROCKY_MOUNTAIN = 931000001

sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
sm.removeEscapeButton()

if sm.askTutorialSkip(SECRET_PLAZA):
    if chr.getLevel() < TARGET_LEVEL:
        sm.addLevel(TARGET_LEVEL - chr.getLevel())
    for quest in SKIP_QUESTS:
        sm.completeQuestNoRewards(quest)
    sm.lockInGameUI(False, True)
    sm.warp(SECRET_PLAZA)
else:
    # facing as GMS 272.3 spawns them (packet capture resistance-opening, 2026-11-27): Jun and Cutie face right
    jun = sm.sendNpcController(JUN, -50, 20, False)
    sm.showNpcSpecialActionByObjectId(jun, "summon", 0)
    ulrika = sm.sendNpcController(ULRIKA, 100, 20)
    sm.showNpcSpecialActionByObjectId(ulrika, "summon", 0)
    von = sm.sendNpcController(VON, 190, 20)
    sm.showNpcSpecialActionByObjectId(von, "summon", 0)
    cutie = sm.sendNpcController(CUTIE, 10, 20, False)
    sm.showNpcSpecialActionByObjectId(cutie, "summon", 0)
    fattie = sm.sendNpcController(FATTIE, 250, 20)
    sm.showNpcSpecialActionByObjectId(fattie, "summon", 0)
    sm.zoomCamera(0, 1500, 0, -1024, 55)
    sm.sendDelay(1200)
    sm.sendDelay(600)
    sm.forcedMove(False, 210)
    sm.sendDelay(600)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1500)
    sm.showEffect("Effect/OnUserEff.img/emotion/whatl", 0, 0, 10, 0, 0, True, 0)
    sm.sendDelay(200)
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("#fc0xFFbfbfbf#(Where'd everyone go?)")
    sm.sendSay("#fc0xFFbfbfbf#(We don't usually play around here...)")
    sm.sendSay("#fc0xFFbfbfbf#(Better go check it out.)")
    sm.forcedMove(False, 200)
    sm.sendDelay(1000)
    sm.showFadeTransition(1000, 0, 3000)
    sm.zoomCamera(0, 1500, 0, 107, 55)
    sm.sendDelay(100)
    sm.forcedMove(False, 80)
    sm.removeOverlapScreen(1000)
    sm.sendDelay(1000)
    sm.sendDelay(500)
    sm.flipNpcByObjectId(jun, True)
    sm.flipNpcByObjectId(cutie, True)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(ULRIKA)
    sm.sendNext("#face0##h0#! You're late!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(VON)
    if not sm.isSceneSkipping():
        sm.sendSay("#face0#What gives? Are you a fraidy-cat or something?#b\r\n\r\n#L0#I'm not scared...#l\t\t\t#L1#Aren't you guys scared?#l")
    sm.forcedMove(False, 70)
    sm.sendDelay(1000)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(JUN)
    sm.sendNext("#face0#R-Really? The grown-ups always say to stay away from #bVerne Mine#k... And I just know those #rBlack Wings#k are watching us from somewhere!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(VON)
    sm.sendSay("#face0#Get a grip, bro. If someone'd seen us sneaking out of #bEdelstein#k, they'd have stopped us. Quit being a chicken.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(JUN)
    if not sm.isSceneSkipping():
        sm.sendSay("#face0#But... Aren't we gonna get in trouble?#b\r\n\r\n\r\n#L0#I ain't no chicken!#l\t\t\t\t\t#L1#He's right. Let's get outta here!#l")
    sm.flipNpcByObjectId(ulrika, False)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(ULRIKA)
    if not sm.isSceneSkipping():
        sm.sendSay("#face0#Yeah! We may as well have some fun while we're here! Besides, if we get caught, the grown-ups'll only be mad at #h0# 'cause they're the oldest!#b\r\n\r\n#L0#*sigh*#l\t\t\t\t#L1#Wait... Is THAT why I got invited?#l")
    sm.sendDelay(500)
    sm.flipNpcByObjectId(ulrika, True)
    sm.sendNext("#face0#Anyway, let's play a game! How about... Ah! Hide-and-seek!")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(JUN)
    sm.sendSay("#face0#Again...?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(VON)
    sm.sendSay("#face0#Laaame.")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(ULRIKA)
    sm.sendSay("#face0#No it's not! I mean, what else would we even play here, huh?!")
    # everyone's "......" balloon over the wait, the player's too (GMS 272.3 packet capture resistance-opening)
    for key, npc in (("01", JUN), ("03", VON), ("04", CUTIE), ("05", FATTIE), ("06", 0)):
        sm.speechBalloonAsGms(key, "......", 3000, npc, 400)
    sm.sendDelay(3000)
    sm.sendNext("#face0#See? Now that that's decided, #h0# was late so they're 'it' first!")
    sm.sendSay("#face0#Close your eyes and count to ten. We'll all go hide!")
    sm.blind(True, 255, 0, 0, 0, 500, 2)
    sm.sendDelay(500)
    sm.sendDelay(1800)
    sm.setParam(BOX_FLIP)
    sm.sendNext("Ten... Nine... Eight... Seven...")
    sm.sendDelay(800)
    if sm.isSceneSkipping():
        # a skip ends direction mode early; clear the effects queued while fast-forwarding
        sm.blind(False, 0, 0, 0, 0, 0)
        sm.removeOverlapScreen(0)
        sm.resetCamera()
    sm.lockInGameUI(False, True)
    sm.sendNpcController(jun, False)
    sm.sendNpcController(ulrika, False)
    sm.sendNpcController(von, False)
    sm.sendNpcController(cutie, False)
    sm.sendNpcController(fattie, False)
    sm.warp(NEGLECTED_ROCKY_MOUNTAIN)
sm.dispose()
