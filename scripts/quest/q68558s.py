# 68558 [Sengoku Warriors] The First of Many - start
BOX_CLOSEABLE = 36
SAKUNO = 9401178
KANNA = 9131015
MOURI_MOTONARI = 9401182
TAKEDA_SHINGEN = 9401180
UESUGI_KENSHIN = 9401181

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendNext("#face0##b#h0##k, did you have a successful journey?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendSay("#face0#Yes, Princess. I secured an alliance with the explorers of Victoria Island.\r\n(You explain the situation with the Black Wings and how the alliance was formed.)")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendSay("#face1#That's welcome news! Most welcome!")
sm.sendSay("#face1#You have found worthy allies for us, indeed. I'm proud of you, #b#h0##k...")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendSay("#face0#...You're too kind.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendSay("#face0#Of course, an alliance must be beneficial to both parties.")
sm.sendSay("#face0#Send our forces out into Maple World. We are already late in joining this conflict.")
sm.sendSay("#face0#I want to know every movement of the #rBlack Wings#k and #rOda Nobunaga#k. We must prove ourselves worthy allies and begin forging new alliances with the other heroes of this dimension.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(MOURI_MOTONARI)
sm.sendSay("#face0#A wise decision. I will prepare to dispatch our troops immediately.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(TAKEDA_SHINGEN)
sm.sendSay("#face1#Haha! A bold move, #bPrincess#k! I'll send my retainer, #bSanada Yukimura#k, to the continent!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(UESUGI_KENSHIN)
sm.sendSay("#face0#And I will send my retainer, #bNaoe Kanetsugu#k, as well.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendSay("#face0#Thank you all for your support.")
sm.completeQuestNoCheck(parentID)
sm.setQuestEx(parentID, "K", "1")
sm.dispose()
