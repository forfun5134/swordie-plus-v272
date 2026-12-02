# Hidden Street : Depressing Audience Room (921140005)
from net.swordie.ms.connection.packet.field import ScenePacket
VON_LEON = 2161023
IFIA = 2161024
LION_KING_GUARDIAN_STATUE = 2161005
BOX_FLIP_CLOSEABLE = 44
BOX_FLIP = 57
BOX_CLOSEABLE = 36
ROOF_OF_THE_FIFTH_TOWER = 211061001

PENDANT = 4037276

if sm.hasQuest(1560) and not sm.hasItem(PENDANT) and sm.canHold(PENDANT, 1):
    von_leon = None
    ifia = None
    try:
        sm.lockInGameUI(True, False)
        sm.blind(True, 255, 0, 0, 0, 0)
        sm.zoomCamera(0, 1000, 0, 720, -300)
        von_leon = sm.sendNpcController(VON_LEON, -95, -190)
        sm.showNpcSpecialActionByObjectId(von_leon, "summon", 0)
        sm.sendDelay(1000)
        ifia = sm.sendNpcController(IFIA, 600, -190)
        sm.showNpcSpecialActionByObjectId(ifia, "summon", 0)
        sm.sendDelay(1000)
        lion_king_guardian_statue = sm.sendNpcController(LION_KING_GUARDIAN_STATUE, 1745, -181)
        sm.forcedMove(True, 550)
        sm.moveNpcByObjectId(ifia, True, 380, 100)
        sm.blind(False, 0, 0, 0, 0, 1500)
        sm.zoomCamera(0, 1000, 6000, 30, -300)
        sm.sendDelay(7000)
        sm.showFadeTransition(1000, 0, 1000)
        sm.zoomCamera(1000, 1500, 1000, 30, -200)
        sm.removeOverlapScreen(1000)
        sm.sendDelay(2000)
        sm.setSpeakerType(3)
        sm.setParam(BOX_FLIP_CLOSEABLE)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(VON_LEON)
        sm.sendNext("#face0#How did you... How did you know about this passage? Only Ifia and I know... Do not again try to claim that SHE told you.")
        sm.setParam(BOX_FLIP)
        sm.sendSay("Everything I said is true. Ifia is here, right in front of your eyes.")
        sm.moveNpcByObjectId(ifia, True, 20, 100)
        sm.sendDelay(1000)
        sm.setParam(BOX_CLOSEABLE)
        sm.setInnerOverrideSpeakerTemplateID(IFIA)
        sm.sendNext("#face0#Leon, can't you see me? Can't you hear my voice?")
        sm.setParam(BOX_FLIP_CLOSEABLE)
        sm.setInnerOverrideSpeakerTemplateID(VON_LEON)
        sm.sendSay("#face0#What are you talking about?! Where is she? Is this some kind of joke?")
        sm.setParam(BOX_FLIP)
        sm.sendSay("You can't hear her? Really? Why, though?")
        sm.setParam(BOX_FLIP_CLOSEABLE)
        sm.setInnerOverrideSpeakerTemplateID(VON_LEON)
        sm.sendSay("#face2#You... look as though you speak the truth. Perhaps she IS here. Perhaps she's talking to me as we speak. But... it doesn't matter now. I'll never be worthy of her again.")
        sm.setParam(BOX_CLOSEABLE)
        sm.setInnerOverrideSpeakerTemplateID(IFIA)
        sm.sendSay("#face0#Why would you say something so heartbreaking...?")
        sm.setParam(BOX_FLIP_CLOSEABLE)
        sm.setInnerOverrideSpeakerTemplateID(VON_LEON)
        sm.sendSay("#face2#Because... my soul belongs to the Black Mage... and there is blood on my hands. Perhaps that's why I can't hear her voice. Is that the price I must pay for my sins...?")
        sm.sendSay("#face2#You, who can hear Ifia. Take this.")
        sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction6.img/effect/lionCastle/illust/1", True, 0, -80, 0, 1500, False, -1, 255))
        sm.sendDelay(4000)
        sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
        sm.sendDelay(1000)
        sm.sendNext("#face0#That pendant contains a picture of Ifia, painted by a royal artist long ago. Through it, I have remembered her, but it no longer belongs with me.")
        sm.sendSay("#face2#My soul has long since burned away in the flames of my revenge. Now, with even those flames gone...I have nothing left. I don't deserve to remember her.")
        sm.sendSay("#face2#If I could turn back time and choose again... I've asked myself such questions countless times... but I fear the answers. Any choice I could have made would have to come to nothing in the end.")
        sm.sendSay("#face0#Go away. I am in no mood for you.")
        sm.blind(True, 255, 0, 0, 0, 500)
        sm.sendDelay(500)
        sm.giveItem(PENDANT)
    finally:
        sm.blind(False, 0, 0, 0, 0, 0)
        sm.lockInGameUI(False, True)
        if von_leon is not None:
            sm.sendNpcController(von_leon, False)
        if ifia is not None:
            sm.sendNpcController(ifia, False)
        sm.warpInstanceOut(ROOF_OF_THE_FIFTH_TOWER, 0)
elif sm.hasQuest(1560) and not sm.hasItem(PENDANT):
    sm.chat("Make room in your Etc inventory.")
    sm.warpInstanceOut(ROOF_OF_THE_FIFTH_TOWER, 0)
else:
    sm.warpInstanceOut(ROOF_OF_THE_FIFTH_TOWER, 0)
