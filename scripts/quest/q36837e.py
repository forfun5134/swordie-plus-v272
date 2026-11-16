# 36837 [Ren] New Shores - end
FAROL = 3006665
LITH_HARBOR_104000000 = 104000000

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(FAROL)
sm.sendNext("#face0#And here you are! Not so bad, right? I heard the first guildie through lost his lunch, so I was expecting it to be a lot worse when my turn came.")
sm.sendSay("#face0#Ah--and welcome to Maple World! This is #bLith Harbor#k, a port city that's a lot like Vallora. Well, there's a lot of fishing and trade at least--there are also some important differences you've got to keep in mind.")
sm.sendSay("#face0#There are adventuring guilds in Maple World, but don't mistake them for the Traveler's Guild in Vallora--none of them are aligned with a particular city or place. Like, you'll be able to take on jobs at the #bBowman Instructional School#k in #bHenesys#k, but most of the day-to-day services are provided by the local governments. It's not a bad system, but... Just don't expect the adventurers here to see you as a fellow traveler.")
sm.sendSay("#face0#Oh, there's actually an instructor in Henesys named #bAthena Pierce#k. She's kind of the representative of the adventurers around here... Reminds me a lot of Karman, actually, even though the guild she leads is completely different.")
sm.sendSay("#face0#Just tell her that you're an #badventurer from Grandis#k and she'll take it from there.")
sm.sendSay("#face0#All right, now let's head into Lith Harbor proper. If you're ready, we can hop on a ferry across the harbor.")
sm.completeQuest(parentID)
sm.warp(LITH_HARBOR_104000000)
sm.dispose()
