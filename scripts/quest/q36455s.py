# 36455 A Knight's Knowledge - Kinu, Knights Test Site 1: three questions; a wrong first or second answer ends the talk (talk to Kinu again), the third has no wrong answer
NEXT_MAP = 993166406
EMPRESS_ANSWER = 2
KNIGHT_OF_LIGHT_ANSWER = 0
BOX_CLOSEABLE = 36
SELF = 549
PLAYER = 1541178
KINU = 1541143

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendNext("#face0#This is a test of knowledge. A knight has to know who and what they're fighting for.")
sm.sendSay("#face0#Haha. Maybe you were expecting to fight a dragon?")
sm.sendSay("#face0#Knowledge is one of the building blocks of dignity. A knight needs both.")
sm.sendSay("#face0#And don't be nervous, these questions aren't that hard. Just basic facts that any knight should know.")
sm.sendSay("#face0#First question:")
sm.sendSay("#face0#What is the name of the true Empress of Maple World?")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
if sm.sendNext("#face0#Her name is \r\n#L0##bAria.#l#k\r\n#L1##bAthena Pierce.#l#k\r\n#L2##bCygnus.#l#k\r\n") != EMPRESS_ANSWER:
    sm.setParam(BOX_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(KINU)
    sm.sendNext("#face0#Hmm, you might be confused. #bEmpress Aria#k reigned long ago. Our Empress is her descendant.")
    sm.dispose()
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendNext("#face0#That's correct! It would not have reflected well on you if you'd gotten that question wrong. Second question, then: ")
sm.sendSay("#face0#What is the name of the Knight of Light, and Chief Knight of the Dawn Warriors?")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
if sm.sendNext("#face0#I would have to say... \r\n#L0# #bMihile.#l#k\r\n#L1# #bHawkeye.#l#k\r\n#L2# #bNeinheart.#l#k\r\n") != KNIGHT_OF_LIGHT_ANSWER:
    sm.setParam(BOX_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(KINU)
    sm.sendNext("#face0#Hmm, not quite. Think about it, and talk to me again.")
    sm.dispose()
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendNext("#face0#Correct! You have a fine memory! Moving right along, here's the last question. There's only one right answer. Think it over carefully.")
sm.sendSay("#face0#What must a knight carry in their heart, above all else?")
sm.setParam(SELF)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#I would have to say... \r\n#L0# #bThe willingness to protect the Empress, no matter what.#l#k\r\n#L1# #bThe courage to sacrifice for a great cause.#l#k\r\n#L2# #bThe strength to face absolute evil.#l#k\r\n")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendNext("#face0#Hahaha. Actually, there is no one right answer to that question. It's designed to make you think -- about why YOU want to be a knight.")
sm.sendSay("#face0#The Empress wants you to consider that question always, and to keep it close to your heart.")
sm.sendSay("#face0#Even if you pass all the tests today, I want you to hold onto that question, and let it keep on guiding you to be the best knight you can be. That said, since you answered the first two questions right, you pass the knowledge Trial!")
sm.sendSay("#face0#Let's move along right away!")
sm.completeQuestNoCheck(parentID)
sm.warp(NEXT_MAP)
sm.dispose()
