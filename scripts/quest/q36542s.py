# 36542 [Dark Sea] Carved in the Heart
BOX_CLOSEABLE = 36
NEINHEART = 2580060
BOX_FLIP_CLOSEABLE = 56
NEINHEART_3006405 = 3006405
QUEST_ALERT = 1099
EREVE_MAGICAL_PRISON = 410007554

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#The Alliance is holding Grendel in the Ereve Magical Prison... I sent word ahead with Brighton, but I have no doubt that he will be eager to assist your mission.")
sm.sendSay("#face0#Maple World owes much to Grendel. He may have been influenced by the Black Mage's philosophy, but that does not mean he is beyond redemption... ")
sm.sendSay("#face0#There are some who argue that the Convergence, and everything it wrought, was authored by Grendel's malice. I confess, there is a part of me that would like to agree with them. But I fear a far more dangerous possibility--that Grendel, in full the competency of his mind...was simply convinced.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("...")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendSay("#face0#Forgive me for burdening you with this before your departure...but I suspect that in this matter, your judgement will be more reliable than mine. Please keep a close eye on Grendel. And please be careful--you know better than anyone how little we can afford to lose you.")
sm.sendSay("#face0#Brighton should be ready for you at the Ereve Magical Prison, if you're prepared to take Grendel into your custody. In the meantime, Edea and I will outfit an airship for your mission.")
sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART_3006405)
if not sm.sendAskYesNo("#face0#Brighton awaits you. Please report to the magical prison, when you are able."):
    sm.dispose()
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.warp(EREVE_MAGICAL_PRISON)
sm.dispose()
