# 65945 Touch of the Divine: Mo Xuan's second job
execfile("scripts/quest/_moxuan_story.py")
MO_XUAN = 9401275
WU_SHEN_REBORN = 65993
WU_SHEN_REBORN_MEDAL = 1143222
sm.playExclSoundWithDownBGM("VoiceWz2.img/Mukhyun/F/Male/9", 100)
line(MO_XUAN, "#face4#(Ah... so there's more to Wu Shen's power after all.)", True)
sm.playExclSoundWithDownBGM("VoiceWz2.img/Mukhyun/F/Male/10", 100)
line(MO_XUAN, "#face4#(What I've been able to use so far was barely scratching the surface.)")
sm.playExclSoundWithDownBGM("VoiceWz2.img/Mukhyun/F/Male/11", 100)
line(MO_XUAN, "#face4#(Training alone isn't going to be enough.)")
sm.playExclSoundWithDownBGM("VoiceWz2.img/Mukhyun/F/Male/12", 100)
line(MO_XUAN, "#face3#(But are life-and-death fights really the only way to improve?)")
sm.giveAndEquip(WU_SHEN_REBORN_MEDAL)
sm.jobAdvance(17510)
sm.completeQuestNoCheck(parentID)
sm.giveExp(8795)
sm.systemMessage("Each time you have a Job Advancement, you'll be able to learn new skills.")
line(MO_XUAN, "#face4#(I think these new skills will be able to make use of this new power.)")
sm.startQuest(WU_SHEN_REBORN)
sm.completeQuest(WU_SHEN_REBORN)
line(MO_XUAN, "#face4#(It's all a matter of practice now.)")
sm.dispose()
