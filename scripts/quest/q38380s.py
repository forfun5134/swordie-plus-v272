# Someone's Forgotten Story (38380): Skylark Rita explains the Maple Behind books
BOX_CLOSEABLE = 36
SKYLARK_RITA = 2500008

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SKYLARK_RITA)
sm.sendNext("#face0#Chirp chirp! Hello! I am #bRita#k and I maintain the #b<Maple Behind>#k in this library. Welcome to the Grand Athenaeum!")
sm.sendSay("#face0#You heard from the librarian, right? All the stories and knowledge of this world are gathered here in the Grand Athenaeum.")
sm.sendSay("#face0#Among them, the #b#eBook of Forgotten History#k#n records the history forgotten by people. At present, no one remembers them, but these are stories that did happen.")
sm.sendSay("#face0#Chirp chirp! You don't understand? Then why don't you enter the story for yourself?")
sm.sendSay("#face0#This book didn't simply record the story, but can send the reader inside the story. The reader becomes the figure that existed in history to experience it firsthand! ")
sm.sendSay("#face0#These stories actually happened in Maple World. You can read the books in any order. Click the book when you're ready to enter the story! ")
sm.sendSay("#face0#Right! If you read at least three books of <Maple Behind>, talk to me and you'll be able to go to the #bForest Beyond the Cabinet#k. Remember that. Chirp chirp! ")
sm.sendSay("#face0#Now enjoy the various stories! ")
sm.completeQuestNoCheck(parentID)
sm.dispose()
