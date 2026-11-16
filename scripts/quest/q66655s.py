# [Guild Castle] Grader, the Vortex of Greed (66655) - Grader offers you a place at his feet and you refuse; done as you finish talking
BOX_CLOSEABLE = 36
BOX_FLIP_CLOSEABLE = 56
GRADER = 9401596

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendNext("#face0#You're a fool who doesn't even know the name of the ruined country you step foot on.")
sm.sendSay("#face0#The energy you tried and failed to wield, I merely absorbed... ")
sm.sendSay("#face1#Do you still think I destroyed the castle?")
sm.sendSay("#face0#If it was the old me, I would have already gotten rid of it but... I like that spirited look of yours. ")
sm.sendSay("#face1#It's not too late. I'll give you a chance.\r\nKneel before me and accept the grace bestowed upon you by my authority. I am the #rtrue castellan#k.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Don't be ridiculous. I'll never fall for your slick words.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GRADER)
sm.sendSay("#face0#Hahaha. I don't know if you're simple, ignorant, or both...\r\nIt's a rookie mistake to draw such a hasty conclusion.")
sm.sendSay("#face0#Since you are a stranger, it must be difficult to decide which one of us is #rlying#k...")
sm.sendSay("#face0#Are you taking the side of humans?\r\nIt's pathetic to see you like this. ")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Right. It's like you said. I came here as if drawn by an #fc0xFFEDAEFF#unknown energy#k. ")
sm.sendSay("#fc0xFFbfbfbf#(But I recognize the eyes of those trying to protect what is precious to them.)#k")
sm.sendSay("#fc0xFFbfbfbf#(That also describes my existence.)#k")
sm.sendSay("Whatever's true or false, I know one thing. You must be stopped.")
sm.completeQuestNoRewards(parentID)
sm.dispose()
