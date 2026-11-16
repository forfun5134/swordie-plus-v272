# [Grand Athenaeum] Visit the Grand Athenaeum (32662): Thales invites the player to the library
BOX_CLOSEABLE = 36
BOX_ASK = 37
LIBRARIAN = 2500002

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(LIBRARIAN)
sm.sendNext("#face0#Hello? I am #b#p2500002##k. It's good to meet someone who takes their training so seriously. How about taking a little break to train your mind?")
sm.sendSay("#face0#Don't think of this as your average visit to the library! You'll #eactually go into the books.#n What do I mean? Well, come find out!")
sm.setParam(BOX_ASK)
if sm.sendAskAccept("#face0#I'll be waiting for you at the #e#bGrand Athenaeum#n#k.\r\n\r\n#b(* The Grand Athenaeum can be entered through the #eDimensional Mirror#n located in each town.)"):
    sm.startQuest(parentID)
sm.dispose()
