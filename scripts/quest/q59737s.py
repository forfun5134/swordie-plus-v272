# 59737 [Stellar Detectives] Cuddly Captive Animals - start. Quest.wz names no start script (selfComplete), but the server
# holds back a Stellar quest without one. The video (part 7, 1:10 to 1:19) shows this part as the end of the "PULSAR's
# Puppetmaster" scene (q59736s.py), so nothing is played here: the quest just completes.
execfile("scripts/quest/_stellar.py")

sm.completeQuestNoCheck(parentID)
sm.setQuestEx(CASE_PROGRESS, str(parentID - 59699), "1")
sm.dispose()
