# Your Endless Story (38381): Skylark Romi explains the Maple Chronicle books
BOX_CLOSEABLE = 36
SKYLARK_ROMI = 2500004

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SKYLARK_ROMI)
sm.sendNext("#face0#Chirp! Hello! I am Romi and I maintain the #b<Maple Chronicle>#k here in the #bGrand Athenaeum#k. Chirp!")
sm.sendSay("#face0#Welcome to the Grand Athenaeum, where all the stories and knowledge of this world are gathered!")
sm.sendSay("#face0#Do you see the mysterious books next to me? Chirp! They all contain your adventures.")
sm.sendSay("#face0#No matter what it is that you experienced in this world, all of it will be recorded in detail. Isn't that amazing? Chirp!")
sm.sendSay("#face0#Is that so hard to believe? Then, why don't you #benter the book#k to see for yourself? If it's a story you've experienced before, you can enter it whenever you want and watch it again!\r\n\r\n#r(* If there's a clear record within the account, the relevant chapter can be browsed by all characters. To ensure a smooth process, an Achievement Update must be done for characters for whom achievements are available.)")
sm.sendSay("#face0#Your adventures will continue to be recorded here. If you want to look back on your stories, you can come here whenever you want! Chirp!")
sm.completeQuestNoCheck(parentID)
sm.dispose()
