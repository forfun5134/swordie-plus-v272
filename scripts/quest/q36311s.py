# 36311 Seal Stone of Victoria Island - Athena Pierce explains the theft; it ends with her promise to talk to Olive
STAGE_RECORD = 36300
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
ATHENA = 1541027
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033
ASK_BLACK_MAGE = 1
ASK_HERO = 2
ASK_NAME = 3
ASKS = (
    (ASK_BLACK_MAGE, "(Ask about the Black Mage)"),
    (ASK_HERO, "(Ask about the hero)"),
    (ASK_NAME, "(Ask about the Seal Stone's name)"),
)


def athena(text, voice=None):
    sm.setParam(BOX_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(ATHENA)
    if voice is not None:
        sm.playExclSoundWithDownBGM("Voice6.img/adventure/9/%d" % voice, 100)
    sm.sendSay(text)


def player(text):
    sm.setParam(SELF_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendSay(text)


def question_menu(asked):
    menu = "#face0##fc0xFFbfbfbf#(What should I ask about?)#k\r\n"
    menu += " ".join("#b#L%d#%s#l" % (number, label) for number, label in ASKS if number not in asked) + " "
    sm.setParam(SELF_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    return sm.sendNext(menu)


sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/9/1", 100)
sm.sendNext("#face1#...IF this letter is true, then Olive really was framed.")
athena("#face1#*sigh* Why didn't I trust her?", 2)
player("#face0#You made the best decision you could with the information you had.")
athena("#face3#Well, that's kind of you.", 4)
athena("#face0#It's good to know she's not the culprit... but there's more to it than that.", 5)
player("#face0#What do you mean?")
athena("#face1#The treasure they stole wasn't just a 'precious jewel.' It's something much more complicated.", 6)
athena("#face1#This particular jewel is what they call a #rSeal Stone#k.", 7)
athena("#face1#In short, it has the #rpower to reshape a continent#k.", 8)
athena("#face1#It was made by one of the #bheroes#k who fought against the #rBlack Mage#k.", 9)
athena("#face1#There are a few other #rSeal Stones#k like it on Victoria Island. Each one is critical in its own way.", 10)
asked = []
while len(asked) < len(ASKS):
    choice = question_menu(asked)
    asked.append(choice)
    if choice == ASK_BLACK_MAGE:
        player("#face0##rWho exactly is the Black Mage?")
        athena("#face1#A villain for the ages. Hundreds of years ago, he invaded Maple World, and destroyed everything he touched.", 12)
        athena("#face0#He even split the continent in two. That's how Victoria Island was formed.", 13)
    elif choice == ASK_HERO:
        player("#face0#You mentioned a hero?")
        athena("#face0#When the Black Mage invaded Maple World, there were five heroes who fought against him.", 15)
        athena("#face0#One of those five created the Seal Stone we're talking about.", 16)
    elif choice == ASK_NAME:
        player("#face0#That's an interesting name for a jewel.")
        player("#face0#Why's it called that? What does reshaping the continent have to do with sealing things?")
        athena("#face0#The short answer is, it was created as a way to #rseal the Black Mage#k.", 18)
        athena("#face0#Before the heroes had their final showdown with him, they prepared two\r\n#bcontingency plans.#k", 19)
        athena("#face0#One, in case they lost the battle.", 20)
        athena("#face0#That was a jewel which would, theoretically, #rbind the Black Mage for eternity#k.", 21)
        athena("#face0#Two, in case that binding failed.", 22)
        athena("#face1#That's the Seal Stone we're talking about. A jewel that, in effect, would #rturn back time#k for the split continent and un-split it. You can see why that was\r\na last resort.", 23)
athena("#face0#Did I answer all your questions?", 24)
player("#face0#Yes, and thanks.")
athena("#face3#It's the least I can do. You've been more than helpful.", 26)
player("#face0#Is there anything else I can do?")
athena("#face0#Well, I wouldn't want to ask you for TOO much, but if you're volunteering... you could accompany Olive.", 28)
athena("#face0#According to this letter, the Master of Disguise's group has a hiding place in the Verne Mine.", 29)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/9/30", 100)
if not sm.sendAskAccept2("#face3#I'm going to send Olive there to clear her name personally. I could send you along too, if you'd like."):
    sm.dispose()
sm.playExclSoundWithDownBGM("Voice6.img/adventure/9/31", 100)
sm.sendNext("#face0#I'll talk to Olive.")
sm.startQuest(parentID)
sm.setQuestEx(STAGE_RECORD, "03", "h1")
sm.completeQuest(parentID)
sm.dispose()
