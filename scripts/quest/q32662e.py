# [Grand Athenaeum] Visit the Grand Athenaeum
BOX_CLOSEABLE = 36
BOX_ASK = 37
LIBRARIAN = 2500002
BONUS_PENDANT = 1122263
BOOK_QUESTS = (32663, 32664, 32665, 32698, 32990, 37834, 38743, 32666)

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(LIBRARIAN)
sm.sendNext("#face0#Come on over! I am #b#p2500002##k. Surprised? I'll have you know my simian parts are my best parts.")
sm.sendSay("#face0#What is this place, you ask? This is the #bGrand Athenaeum#k. All the knowledge and records of this world are enshrined here.")
sm.sendSay("#face0#Many people don't know it, but this world's stories write themselves into their own book when they happen. No pens or ink required! New books continue to pile up in this place even now.")
sm.sendSay("#face0#Not only the #bforgotten history#k that no one remembers, but even #ball your adventures#k are stored in the Grand Athenaeum.")
sm.sendSay("#face0#As you look through the books here, you can look back on your life or enter the stories by #bbecoming the figures that actually existed#k.")
sm.sendSay("#face0#Hahaha. Do you think I'm lying? Why don't you check it out for yourself?")
sm.sendSay("#face0#Let's see... It's too much for you to read all the books here. Oh, you can first read the books maintained by #bSkylark Rita#k and #fc0xFFea3d6d#Romi#k.")
sm.sendSay("#face0#Go talk to Romi and Rita! They will tell you which books you can read.")
sm.sendSay("#face0#Oh right, I want to give you a small gift in commemoration of your visit to the library... Since you're in a library, you should read a book, no?")
sm.sendSay("#face0#If you read a few books maintained by #bRita#k, I'll give you a gift! What do you say?")
sm.setParam(BOX_ASK)
if sm.sendAskAccept("#face0#Hmm, seven is too many, so how about you clear #bthree in any order#k, and I'll give you a #bneat gift#k! Are you up for the challenge?\n\n - #i" + str(BONUS_PENDANT) + "#   #b#t" + str(BONUS_PENDANT) + "##k"):
    sm.completeQuest(parentID)
    for book in BOOK_QUESTS:
        sm.startQuest(book)
    sm.setParam(BOX_CLOSEABLE)
    sm.sendSay("#face0#You can read the various stories here whenever you want! Hear the explanation from Rita and Romi.")
sm.dispose()
