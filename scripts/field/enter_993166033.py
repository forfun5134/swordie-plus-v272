# Hidden Street : Explorer Job Advancement Map (993166033) - the mysterious voice speaks; the quest that sent the player
# here keeps the map to go back to (quest-ex rMap). The Mysterious Voice Returns (36329) and Resonance of the
# Mysterious Voice (36333) set the quest's talk flag; Echoes of the Mysterious Voice (36334) answers the player's
# questions and completes there.
THE_MYSTERIOUS_VOICE_RETURNS = 36329
RESONANCE_OF_THE_MYSTERIOUS_VOICE = 36333
ECHOES_OF_THE_MYSTERIOUS_VOICE = 36334
BOX = 37
SELF = 549
MYSTERIOUS_VOICE = 1541063
PLAYER = sm.getExplorerStorySpeaker()
FONT = u"#fn\uff81\uffcb\uffc2\uffd8\uff81\uffcb\uffc8\uffd4\uff81\uffca\ufff3\uffe0\uff81\uffcb\uffd4\uffd5 ExtraBold##fs30#"
RETURNS_LINES = (
    ("Voice6.img/adventure/24/5", "Good-natured warrior.", 3000, 3500),
    ("Voice6.img/adventure/24/6", "You have the will to be awakened.", 3300, 3800),
    ("Voice6.img/adventure/24/7", "Remember your heart's desire to help those in need.", 5100, 5600),
    ("Voice6.img/adventure/24/8", "Your heart is the seed that will grow and flourish.", 5100, 5600),
)
RESONANCE_LINES = (
    ("Voice6.img/adventure/24/9", "Warrior of benevolent willpower.", 3200, 3700),
    ("Voice6.img/adventure/24/10", "Your strength of will has at last awakened.", 4300, 4800),
    ("Voice6.img/adventure/24/11", "Remember, your heart wants to be stronger, for others' sake.", 6000, 6500),
    ("Voice6.img/adventure/24/12", "Your heart will lead you to your fate.", 3800, 4300),
)
ECHOES_LINES = (
    ("Voice6.img/adventure/24/29", "Walk the fated path with awakened power.", 4000, 4500),
    ("Voice6.img/adventure/24/30", "For the chaos, long since faded...", 3400, 3900),
    ("Voice6.img/adventure/24/31", "...is gathering again.", 3000, 3500),
)
ASK = "#face0##fc0xFFbfbfbf#(What should I ask?)#k"
QUESTIONS = ((0, "(Ask about the voice.)"), (1, "(Ask about the power.)"), (2, "(Ask about fate.)"))


def enter():
    sm.lockInGameUI(True, False)
    sm.removeAdditionalEffect()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.blind(True, 255, 0, 0, 0, 0, 2)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.showEffect("Effect/Direction26.img/adventure/effect/5", -1, 0, -300, 0, 1, True, 0)


def speak(lines):
    for voice, text, duration, delay in lines:
        sm.playExclSoundWithDownBGM(voice, 100)
        sm.createFieldTextEffect(FONT + text, 0, duration, 4, 0, -80, 0, 4, 1, 300, 300)
        sm.sendDelay(delay)


def leave(quest):
    sm.sendDelay(500)
    sm.blind(True, 255, 0, 0, 0, 500, 2)
    sm.sendDelay(500)
    back = sm.getQRValue(quest, "rMap")
    sm.lockInGameUI(False, True)
    if back.isdigit():
        sm.warp(int(back))


def hear_the_voice(quest, lines):
    enter()
    speak(lines)
    sm.setQRValue(quest, "talk", "1")
    leave(quest)


def about_the_voice():
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/16", 100)
    sm.sendNext("#face0#I was a man, who gave his heart to calm the chaos of his time, as the Goddess willed. I wonder if history remembers me.")
    sm.setParam(SELF)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay("#face0#Are you that legendary Explorer?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/17", 100)
    sm.sendSay("#face0#A legendary Explorer... Is that what they call me now?")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/18", 100)
    sm.sendSay("#face0#I was born as an ordinary human child. I was an orphan, but I was not alone.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/19", 100)
    sm.sendSay("#face0##bSugar#k was always beside me.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/20", 100)
    sm.sendSay("#face0#Eventually, I realized who she was. But no matter how much we enjoyed spending time together, she always seemed sad, consumed with guilt.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/21", 100)
    sm.sendSay("#face0#She'd created me to save the world... \r\nand she would have to watch me die to do it.\r\n#bIn that tragic fate, we were both intertwined#k.")


def about_the_power():
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/22", 100)
    sm.sendNext("#face0#Your power flows from mine, as it flows to men and women #bwho desire a safe, stable world#k, and have the heart to bring it about.")


def about_fate():
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/25", 100)
    sm.sendNext("#face0#You are the one who inherited my fate.\r\nLet your good will be a torch to light the way.")
    sm.setParam(SELF)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay("#face0#Is my fate to defeat the Black Mage?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/26", 100)
    sm.sendSay("#face0#If the chaos of your time began with him, then yes. But #bhow that fate transpires is up to you#k.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/27", 100)
    sm.sendSay("#face0#My will is your will, but my choices are not your choices.")


ANSWERS = {0: about_the_voice, 1: about_the_power, 2: about_fate}


def last_meeting():
    enter()
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/13", 100)
    sm.sendNext("#face0#Warrior on the fated path...")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/14", 100)
    sm.sendSay("#face0#Have you still not realized where your path leads?")
    sm.setParam(SELF)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay("#face0#Who are you?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/15", 100)
    sm.sendSay("#face0#I am your will, as you are mine. You have awakened to your full potential... and so, this will be our last meeting. If there is anything you wish to know, I will answer.")
    asked = []
    while len(asked) < len(QUESTIONS):
        menu = ASK + "".join("\r\n#L%d#%s#l" % (i, text) for i, text in QUESTIONS if i not in asked)
        sm.setParam(SELF)
        sm.setInnerOverrideSpeakerTemplateID(PLAYER)
        choice = sm.sendSay(menu)
        if choice in ANSWERS and choice not in asked:
            asked.append(choice)
            ANSWERS[choice]()
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(MYSTERIOUS_VOICE)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/24/28", 100)
    sm.sendSay("#face0#I believe I've told you everything I can.")
    sm.sendDelay(500)
    speak(ECHOES_LINES)
    sm.completeQuestNoCheck(ECHOES_OF_THE_MYSTERIOUS_VOICE)
    leave(ECHOES_OF_THE_MYSTERIOUS_VOICE)


if sm.hasQuest(THE_MYSTERIOUS_VOICE_RETURNS) and sm.getQRValue(THE_MYSTERIOUS_VOICE_RETURNS, "talk") != "1":
    hear_the_voice(THE_MYSTERIOUS_VOICE_RETURNS, RETURNS_LINES)
elif sm.hasQuest(RESONANCE_OF_THE_MYSTERIOUS_VOICE) and sm.getQRValue(RESONANCE_OF_THE_MYSTERIOUS_VOICE, "talk") != "1":
    hear_the_voice(RESONANCE_OF_THE_MYSTERIOUS_VOICE, RESONANCE_LINES)
elif sm.hasQuest(ECHOES_OF_THE_MYSTERIOUS_VOICE):
    last_meeting()
sm.dispose()
