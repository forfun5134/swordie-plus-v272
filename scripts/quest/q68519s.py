# 68519 [Hayato] Princess Sakuno's Gift - start (4th job). Quest.wz: auto-starts from Princess Sakuno (9130021) once the previous job
# quest is done; its startscript is q68519s and its Act is empty, so the script advances the job, like q68538s
# ([Kanna] A New Home, written from GMS logs). Its only line in the client data is QuestInfo/0, shown here; the
# letter's own text isn't in the client data.
FROM_JOB = 4111
TO_JOB = 4112

sm.setPlayerAsSpeaker()
sm.sendNext("A missive from Princess Sakuno arrives.")
if chr.getJob() == FROM_JOB:
    sm.jobAdvance(TO_JOB)
sm.startQuestNoCheck(parentID)
sm.completeQuest(parentID)
sm.dispose()
