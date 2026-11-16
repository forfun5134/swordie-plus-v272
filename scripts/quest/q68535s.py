# 68535 [Kanna] Full-on Attack - start
execfile("scripts/quest/_dialogue.py")

MORI_MOTONARI_TALK = 9402394
MOURI_MOTONARI = 9401182
KANNA = 9131016
MORI_SOLDIER = 9402401
QUEST_ALERT = 1099
HONNOU_JI_SOUTHERN_GATES = 874010500

setSpeaker(SPEAKER_NPC, MORI_MOTONARI_TALK, BOX_CLOSEABLE, 1)
sm.setInnerOverrideSpeakerTemplateID(MOURI_MOTONARI)
if not sm.sendAskYesNo("#face0#I'll order the charge as soon as you're ready. Are you ready?"):
    sm.dispose()
boxSpeaker(KANNA, BOX, 1)
sm.sendNext("#face1#Yes, I'm ready.")
boxSpeaker(MOURI_MOTONARI, BOX, 1)
sm.sendSay("#face2#Good. Troops, advance to #rHonnou-ji#k!")
sm.playSound("Sound/PL_Sound2.img/victoryshout", 100)
boxSpeaker(MORI_SOLDIER, BOX, 1)
sm.sendSay("#face0#RAHHHHH!")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.warp(HONNOU_JI_SOUTHERN_GATES)
sm.dispose()
