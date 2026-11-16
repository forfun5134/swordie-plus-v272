# 20894 The Empress' Chief Knight
BOX_CLOSEABLE = 36
BOX_FLIP_CLOSEABLE = 56
NEINHEART = 1541133
CYGNUS = 1541130
QUEST_ALERT = 1099
QUEST_102107 = 102107
CHIEF_KNIGHT_MEDAL = 1142069

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0##h0#, well done. Her Majesty is resting with Shinsoo.")
sm.sendSay("#face0##h0#... you saved the Empress. From a knight-in-training to a true knight in shining armor. You inspire your fellows every day.")
sm.sendSay("#face1#Your #bstrength, your courage, your faith#k... By your example are the Knights made stronger.")
sm.sendSay("#face0#That aside, regarding the incident at the #bTemple of Time#k...  Eckhart has given me the details. Oz described a strange force assaulting you and the Empress.")
sm.sendSay("#face0#Do you know who they were, this enemy you fought?")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("No... But they didn't look like the Black Wings. Their uniforms had the sign of a #rbutterfly#k.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendSay("#face0#Hmm, a #rbutterfly...?#k I see... It seems we have a #rnew foe#k to deal with.")
sm.sendSay("#face0#We're still puzzling out what exactly happened at the Gate to the Future, but by our informants' accounts, the black fog at the entrance is gone. We're preparing a #bfull-scale investigation#k.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("I see. Understood, sir.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendSay("#face1#Take heart. That fog is gone because of you.")
if not sm.sendAskAccept2("#face0#Ah, and I believe #bHer Majesty has something to say to you#k."):
    sm.dispose()
if not sm.canHold(CHIEF_KNIGHT_MEDAL):
    sm.sendSay("Please make space in your Equip inventory.")
    sm.dispose()
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/19/1", 100)
sm.sendNext("#face0##h0#, you came. How is your wound? ...I have something to tell you.")
sm.setQuestEx(QUEST_102107, "F", "0")
sm.setQuestEx(QUEST_102107, "T", "305")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/19/2", 100)
sm.sendSay("#face0#Do you remember when you first joined the knights? You worked harder than anyone. Each day, you've grown stronger. You have #bstood for your beliefs, protected the weak, and never once have you lost your heart.#k")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/19/3", 100)
sm.sendSay("#face0#Your efforts and achievements deserve recognition, as a shining example to all of us.")
sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/19/4", 100)
sm.sendSay("#face0#Therefore, I would like to appoint you to a #bnew position#k, a new #bChief Knight#k among the Cygnus Knights...")
if sm.sendAskAccept2("#face0#Will you accept?"):
    jobId = sm.getChr().getJob()
    sm.jobAdvance(jobId + 1)
    cocSkillID = int(str(sm.getChr().getJob()) + "1000")
    sm.giveSkill(cocSkillID, 0, 30)
    sm.giveItem(CHIEF_KNIGHT_MEDAL)
    sm.completeQuest(parentID)
    sm.sendNext("#face0#I, Empress Cygnus, dub you a Chief Knight of the Cygnus Knights.")
    sm.playExclSoundWithDownBGM("Voice7.img/cygnus2022/19/5", 100)
sm.dispose()
