# 59701 [Stellar Detectives] Memories Best Un-Forgotten - start
execfile("scripts/quest/_stellar.py")

chase("It definitely seems like there used to be more written in the diary, but how can I find out what's been erased?", True)
chase("Grendel the Really Old in Ellinia's Library is supposed to be a wizard at divining the past and interpreting dreams. Maybe I should pay him a visit.")
chase("I'm sure Grendel will be able to at least point me in the right direction.")
setSpeaker(SPEAKER_NPC, CHASE, BOX_THOUGHT, 1)
if sm.sendAskYesNo("Let's move right away. #b(If you accept, you'll travel there automatically.)#k"):
    sm.startQuest(parentID)
    sm.warp(LIBRARY_MAP)
sm.dispose()
