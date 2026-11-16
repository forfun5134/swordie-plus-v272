from net.swordie.ms.client.character.skills.temp import CharacterTemporaryStat

SURLS_REQUEST_2 = 23113
BAVAN = 2159489
BOX_FLIP = 57
BOX = 37
BOX_WIDE = 130
SECRET_PLAZA = 310010000

SURL = 2152010
SURL_POTION = 2210061
SCENE_MAP = 931000460

bavan = None
disguised = False
finished = False
try:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.forcedFlip(False)
    bavan = sm.sendNpcController(BAVAN, 75, -23)
    sm.showNpcSpecialActionByObjectId(bavan, "summon", 0)
    sm.zoomCamera(0, 1500, 0, -650, -20)
    sm.sendDelay(1500)
    sm.blind(True, 100, 0, 0, 0, 1000)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1000)
    sm.forcedMove(False, 240)
    sm.sendDelay(2000)
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("#fc0xFFbfbfbf#(There's #p2152016#.)")
    sm.sendSay("#fc0xFFbfbfbf#(Let's see... Coast is clear. Now, for the potion...)")
    sm.sendDelay(1000)
    sm.sendNext("#fc0xFFbfbfbf#(Ew. That color is...not appetizing. *sigh* It's for the mission. Bottoms up!)")
    sm.playSound("hilah/Used", 100)
    sm.sendDelay(1000)
    sm.useItem(SURL_POTION)
    disguised = True
    sm.sendDelay(2000)
    sm.sendNext("#fc0xFFbfbfbf#(Whoa! I actually turned into #p2152010#!)")
    sm.sendSay("Ahem. #fc0xFFbfbfbf#(Even my voice has changed...)")
    sm.sendSay("#fc0xFFbfbfbf#(All right. I've just got to find #p2152016# and pretend to be #p2152010# to create an alibi.)")
    sm.sendDelay(1000)
    sm.zoomCamera(4000, 1500, 4000, 60, -20)
    sm.forcedMove(False, 600)
    sm.sendDelay(4000)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(BAVAN)
    sm.sendNext("#face0#Hm? You're...Purl, right? No? Well, no matter. What brings you here? Have you come to report suspicious activity? Well, spit it out!")
    sm.setParam(BOX_WIDE)
    if not sm.isSceneSkipping():
        sm.sendSay("So... \r\n#b#L0# My business hasn't been doing well. Could you give me a break on taxes this year? #l\r\n#L1# I see you're a generous man, judging from your generous belly. #l\r\n#L2# I have an IOU from you! Pay up! #l")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(BAVAN)
    sm.sendNext("#face0#Ha! Everyone knows your business is booming! Don't lie. You're the last person who needs a break on taxes! Now stop that nonsense and scram.")
    sm.sendSay("#face0#Ugh, people are so inconsiderate nowadays. If they want me to do them a favor, the least they can do is bring me a gift. A present.\r\n#b(He continues to grumble to himself while rubbing his tummy.)#k")
    sm.sendDelay(1000)
    sm.forcedFlip(True)
    sm.forcedMove(True, 100)
    sm.zoomCamera(1000, 1500, 1000, -100, -20)
    sm.sendDelay(2000)
    sm.setParam(BOX_FLIP)
    sm.sendNext("#fc0xFFbfbfbf#(That should be enough to establish an alibi.)")
    sm.sendSay("#fc0xFFbfbfbf#(I should head back now.)")
    sm.sendDelay(1500)
    sm.forcedMove(True, 600)
    sm.zoomCamera(4000, 1500, 4000, -600, -20)
    sm.sendDelay(1500)
    sm.blind(True, 255, 0, 0, 0, 500)
    sm.sendDelay(2000)
    sm.lockInGameUI(False, True)
    sm.startQuest(SURLS_REQUEST_2)
    finished = True
finally:
    # Also recover when a dialogue is closed before the scene finishes.
    if disguised:
        sm.removeCTS(CharacterTemporaryStat.Morph)
    if bavan is not None:
        sm.sendNpcController(bavan, False)
    if not finished:
        sm.blind(False, 0, 0, 0, 0, 0)
        sm.resetCamera()
        sm.lockInGameUI(False, True)
    if sm.getFieldID() == SCENE_MAP:
        sm.warp(SECRET_PLAZA)
sm.dispose()
