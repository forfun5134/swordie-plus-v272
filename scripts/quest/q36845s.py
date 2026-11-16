# 36845 [Heliseum] To Pantheon - start
BOX_CLOSEABLE = 36
NEINHEART = 3005200
NEINHEART_NPC = 1101002
REN = 3006670
PANTHEON = 400000000

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#It's good to see you again, Ren. But I fear that any further pleasantries must be cut short--I sent urgent word to you because there is an emergency unfolding in Grandis.")
sm.sendSay("#face0#The Nova, our closest allies in Grandis, have submitted a formal request for aid from the Maple Alliance. As a native of Grandis, the Empress asks if you would be willing to accompany our forces to Pantheon.")
sm.sendSay("#face0#We've all been moved by the plight of the Nova, and their efforts to recover their lost capital. Are you willing to help them?")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face7##fc0xFFbfbfbf#(The Nova... Karman's people. He told me that most of them are sheltering behind a barrier in Pantheon after the High Flora conquered their capital...)")
sm.sendSay("#face7##fc0xFFbfbfbf#(Saya and I tried to reach Pantheon to help them in the past, but we were never able to get past the barrier...)")
sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART_NPC)
if not sm.sendAskYesNo("#face7##fc0xFFbfbfbf#(It seems right to visit Pantheon and help them now.)\r\n\r\n#b(* If you accept, you'll move to Pantheon.)"):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#Very well. Then I shall send you to Pantheon immediately. Please seek out a Nova named #bBeldar#k upon your arrival, I'll send him word that you're coming.")
sm.startQuest(parentID)
sm.warp(PANTHEON)
sm.dispose()
