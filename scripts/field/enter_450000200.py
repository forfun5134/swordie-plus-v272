# Direction : Communing with Erda (450000200), on entering: the Erdas speak to the player (quest 1460)
from net.swordie.ms.ext import ServerHooks
CALL_OF_THE_ERDAS = 1460
THE_ERDA_FLOW = 1540940
MEMORY_KEEPERS_ROOM = 270010111
if sm.hasQuest(CALL_OF_THE_ERDAS):
    sm.setQuestEx(CALL_OF_THE_ERDAS, "see", "1")
    if not ServerHooks.isAutomated(sm.getChr()):
        sm.lockInGameUI(True, False)
        sm.removeEscapeButton()
        sm.removeAdditionalEffect()
        sm.hideUser(True)
        sm.setStandAloneMode(True)
        sm.blind(True, 255, 0, 0, 0, 0)
        sm.zoomCameraNoResponse(0, 2500, 0, 0, 0)
        sm.sendDelay(1500)
        sm.setSpeakerType(3)
        sm.setParam(5)
        sm.setInnerOverrideSpeakerTemplateID(THE_ERDA_FLOW)
        sm.sendNext("Hey, um, anybody? Can anybody hear me?")
        sm.setParam(17)
        sm.sendSay("Huh? This voice...")
        sm.zoomCameraNoResponse(8000, 1000, 8000, 0, 0)
        sm.blind(False, 0, 0, 0, 0, 6000)
        sm.sendDelay(1000)
        sm.playSound("Sound/SoundEff.img/blackHeaven/toair")
        sm.sendDelay(5400)
        sm.setParam(5)
        sm.sendNext("Oh, yay! It's somebody!")
        sm.sendSay("So... hi! I'm the... er, we're the Erdas! Me and my friends make up everything in the whole wide world. Isn't that neat? We used to flow through the World Tree like syrup... But now that the World Tree is kinda gone, the Black Mage has been stealing us away, little by little.")
        sm.sendSay("It's super scary! There's like, this big hand that comes out of #ra giant door#k, and it's all RAR IMMA TAKE YOU AWAY! I mean, it doesn't say that... 'cause it's a hand. That's just the vibe I get.")
        answer = -1
        while answer != 3:
            answer = sm.sendSay("...Aww, nuts! We're out of time already? Quick, do you have any questions? Make them good ones!\r\n\r\n#L0# #bWhy is the Black Mage trying to take you?#l\r\n#L1# What exactly ARE you?#l\r\n#L2# How do I accept your power?#l\r\n#L3# Nah, I'm good.#l")
            if answer == 0:
                sm.sendNext("I'm pretty sure the Black Mage wants to use us to create a #rwhole new world#k. I forgot how long things have been super scary, but if it keeps up, we're all gonna be gone soon! And that means\r\n#byour world goes bye-bye#k too!")
            elif answer == 1:
                sm.sendNext("We're energy! Pure, formless power, propping up the whole wide world. Everything comes from us, animal, vegetable, or mineral, and returns to us when it's... y'know... done.")
            elif answer == 2:
                sm.sendNext("Just believe in yourself! Think happy thoughts! And talk to the\r\n#bgoddess#k of your world. She's super helpful.")
        sm.sendNext("Okay, well, I'd better get back to... um, existing. Good talking to you!")
        sm.sendSay("Remember, the fate of all existence lies in your hands. So don't mess this up!")
        sm.blind(True, 255, 0, 0, 0, 500)
        sm.sendDelay(500)
        sm.setParam(17)
        sm.sendSay("What... was that I just saw? I need to talk to the #bMemory Keeper#k again.")
        sm.sendDelay(500)
        sm.hideUser(False)
        sm.setStandAloneMode(False)
        sm.lockInGameUI(False, False)
    sm.warpInstanceOut(MEMORY_KEEPERS_ROOM)
sm.dispose()
