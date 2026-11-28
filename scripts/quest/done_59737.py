# 59737 [Stellar Detectives] Cuddly Captive Animals. Quest.wz names no start script: the client accepts it from the
# quest notifier and completes it at once (selfComplete, nothing asked). Its part of the story is the end of PULSAR's
# Puppetmaster (enter_867111038), so only the case step is recorded here.
execfile("scripts/quest/_stellar.py")

sm.setQuestEx(CASE_PROGRESS, str(parentID - 59699), "1")
sm.dispose()
