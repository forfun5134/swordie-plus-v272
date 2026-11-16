# id 331001110 (Hideout : Training Room 1), field 331001110
# Kinesis is created here (Classic: the tutorial as on the official servers; Express: skip it, see PlayStyleModule)
from net.swordie.ms.client.character import PlayStyleModule

JAY = 1531001
KINESIS_M = 1531000
KINESIS_F = 1531052
FIRST_JOB = 14200
PAWN_CHESS_PIECE = 1353200
def skip_tutorial():
    if sm.getQRValue(22700) not in (None, "") and not PlayStyleModule.isSkipRun(chr):
        return False  # back in the training room later: no question
    sm.setSpeakerID(2007)  # Maple Administrator
    sm.removeEscapeButton()
    if sm.askTutorialSkip(331001000):
        sm.createQuestWithQRValue(22700, "V01=1;V02=1;kinetuto=1;kinetuto2=1;E1=1;E2=1;E3=1")
        for quest in (22711, 22714, 22715):
            sm.completeQuestNoRewards(quest)
        sm.lockInGameUI(False, True)
        sm.jobAdvance(FIRST_JOB)
        sm.giveAndEquip(PAWN_CHESS_PIECE)
        sm.warp(331001000)
        return True
    return False


if not skip_tutorial():
    female = chr.getAvatarData().getAvatarLook().getGender() == 1
    kinesis = KINESIS_F if female else KINESIS_M
    kinesis_voice = "Voice3.img/Kinesis/%s/%d_%s.mp3"

    def jay_says(text, voice, first=False):
        sm.setInnerOverrideSpeakerTemplateID(JAY)
        sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/Etc/%d.mp3" % voice, 100)
        if first:
            sm.sendNext("#face9#" + text)
        else:
            sm.sendSay("#face9#" + text)

    def kinesis_says(text, voice, first=False):
        sm.setInnerOverrideSpeakerTemplateID(kinesis)
        sm.playExclSoundWithDownBGM(kinesis_voice % ("Female", voice, "F") if female else kinesis_voice % ("Male", voice, "M"), 100)
        if first:
            sm.sendNext(text)
        else:
            sm.sendSay(text)

    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.forcedFlip(True)
    sm.removeAdditionalEffect()
    sm.playSound("Sound/Ambience.img/flare_ready", 100)
    sm.setSpeakerType(3)
    sm.setParam(37)
    sm.setColor(1)
    jay_says("Testing, testing, 1, 2, 3. Eh, you can hear me fine. You ready to show off?", 458, True)
    kinesis_says("I don't think so, Jay. Something is very wrong down here.", 459)
    jay_says("What? No. I triple-checked everything. How dare you make me doubt myself.", 460)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(300)
    sm.blind(False, 0, 0, 0, 0, 250)
    sm.sendDelay(300)
    sm.sendDelay(4000)
    sm.createFieldTextEffect("#fnﾳﾪﾴﾮﾰ￭ﾵ￱ ExtraBold##fs26#Kinesis's Hideout\r\n #fs14#- Training Room -", 100, 2500, 4, 0, 0, 1, 4, 0, 0, 0)
    kinesis_says("Then why does it say I'm starting at #bLevel 10#k?", 461, True)
    kinesis_says("You and I both know I can crush #bLevel 10#k. Dial it up to something fun, will you?", 462)
    jay_says("I told you, I still need basic data on your agility and psychokinetic abilities. Since, y'know, you fried my hard drives last time.", 463)
    kinesis_says("Not my fault if your tech can't keep up. Just don't make it too boring, alright?", 464)
    jay_says("Look, this won't take long. We'd be halfway done already if you hadn't stopped to complain. Move forward and follow the signs.", 465)
    sm.playSound("Sound/Field.img/flowervioleta/wink", 100)
    sm.sendDelay(1000)
    kinesis_says("Hold it. We're still missing something.", 466, True)
    jay_says("#face10#Seriously? What now?", 467)
    kinesis_says("#face3#We need music, man! Put on something from my pump-up playlist.", 468)
    sm.setInnerOverrideSpeakerTemplateID(JAY)
    sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/Etc/469.mp3", 100)
    sm.sendSay("#face9#......")
    sm.playSound("Sound/SoundEff.img/blackHeaven/switch_push", 100)
    sm.sendDelay(300)
    sm.changeBGM("Bgm42/TheBeast2", 0, 0)
    sm.sendDelay(3000)
    kinesis_says("#face2#Perfect. Let's get started.", 470, True)
    sm.showFadeTransition(0, 1000, 3000)
    sm.zoomCamera(0, 3000, 0, 1477, -68)
    sm.sendDelay(300)
    sm.removeOverlapScreen(1000)
    sm.playSound("Sound/SoundEff.img/PvP/80001740_Use", 100)
    sm.onLayer(500, "0", 800, 0, 12, "Map/Effect2.img/kinesis/chaKineF" if female else "Map/Effect2.img/kinesis/chaKine", 5, True, -1, False)
    sm.moveLayer(300, "0", -800, 0)
    sm.sendDelay(4500)
    sm.playSound("Sound/SoundEff.img/12thMS/jump_m", 100)
    sm.offLayer(500, "0", False)
    sm.moveLayer(300, "0", 800, 0)
    sm.sendDelay(500)
    sm.showFadeTransition(0, 1000, 3000)
    sm.zoomCamera(0, 1000, 2147483647, 2147483647, 2147483647)
    sm.moveCamera(True, 0, 0, 0)
    sm.sendDelay(300)
    sm.removeOverlapScreen(1000)
    sm.lockInGameUI(False, True)
    sm.createQuestWithQRValue(22700, "V01=0")
    sm.createQuestWithQRValue(22700, "V01=0;V02=0")
