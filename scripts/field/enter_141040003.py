# Riena Strait : Frostwitch Barbara (141040003)
MAPLE_ADMINISTRATOR = 9010000
A_WARRIORS_PRIDE = 32192
GLACIAL_OBSERVATORY = 141000000
PUTAN = 1510000
ALVESH = 1510003
DACHI = 1510005
NORA = 1510007
FROSTWITCH_BARBARA = 1510008
HELMSMAN_TANYA = 1510006

sm.setSpeakerType(3)
sm.setParam(5)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
skipped = sm.sendAskYesNo("Would you like to skip the cutscenes?")
if not skipped:
    sm.lockInGameUI(True)
    sm.blind(1, 255, 0, 0)
    sm.moveCamera(0, -100, 100)
    sm.sendDelay(500)
    sm.blind(0, 0, 0, 800)
    sm.setSpeakerType(3)
    sm.setParam(45)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(PUTAN)
    sm.sendNext("Heaven above, I have had memory! When I was baby! You... You are the mother who saved me!")
    sm.setInnerOverrideSpeakerTemplateID(ALVESH)
    sm.sendSay("This hero remembers it as well... I-I never thought... OH MS. BARBARA! BWAAAAH!!")
    sm.setInnerOverrideSpeakerTemplateID(DACHI)
    sm.sendSay("If what ya say's true. you've been here for decades! You're the mother of us all!")
    sm.setInnerOverrideSpeakerTemplateID(NORA)
    sm.sendSay("My heart... Exploding with love...")
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(FROSTWITCH_BARBARA)
    sm.sendSay("Cut the crap and stay for dinner!")
    sm.sendSay("And if you care about me that much...")
    sm.sendDelay(1000)
    sm.sendNext("#r#eSTOP fighting each other!#n#k")
    sm.setParam(45)
    sm.setInnerOverrideSpeakerTemplateID(PUTAN)
    sm.sendSay("O-okay...")
    sm.moveCamera(180, -600, 130)
    sm.sendDelay(2785)
    sm.setInnerOverrideSpeakerTemplateID(NORA)
    sm.sendNext("Yeah, stop fighting and hug it out!")
    sm.setInnerOverrideSpeakerTemplateID(HELMSMAN_TANYA)
    sm.sendSay("All thanks to these little mackerel!")
    sm.lockInGameUI(False)
sm.startQuestNoCheck(A_WARRIORS_PRIDE)
sm.warp(GLACIAL_OBSERVATORY)
sm.dispose()
