# Advanced Knighthood trial (36510): Eckhart passes the Knight who beat the inner darkness
execfile("scripts/quest/_dialogue.py")

ECKHART = 1541137

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ECKHART)
sm.sendNext("#face0#So, you beat your shadow, huh? How'd that feel?")
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("I'm...\r\n#L0# #bI will not be defeated by my inner darkness. I will gladly walk the path without getting lost in the dark.#l#k\r\n#L1# #bI did beat it, but I think it's always going to be a part of me.#l#k\r\n")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ECKHART)
sm.sendNext("#face0#Ha, sounds like you've got the right idea. There's darkness in every heart; we all know that. But people like us, we live in the dark. So what we've got to do is #bmake that darkness ours.#k")
sm.sendSay("#face1#All right, your faith passes inspection. Go see the Empress. She'll open a new path for you.")
sm.completeQuest(parentID)
sm.dispose()
