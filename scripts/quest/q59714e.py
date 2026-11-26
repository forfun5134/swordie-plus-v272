# 59714 [Stellar Detectives] Traces of Mana - end: Kanna reads Nenne's Mana Particles. Lines as in the GMS
# playthrough (Jaqdaw, "Stellar Detective 2", 13:18 to 13:25).
execfile("scripts/quest/_stellar.py")

TRACES_OF_MANA = 59714
MANA_PARTICLES = 4034894
CLEAR_EXP = 275400

if sm.hasQuest(TRACES_OF_MANA) and sm.hasItem(MANA_PARTICLES, 20):
    scene(KANNA, "This is definitely Nenne's aura, and the closer we get to Perion, the stronger it grows.", True)
    scene(CHASE, "Then let's hurry to Perion and search for Tutu and Nenne's trail! We should also interrogate that merchant Mrs. Ming Ming mentioned!")
    scene(PLAYER, "So they did go to Perion. Well, I know where I'm going next.")
    scene(PLAYER, "Hopefully the merchant is still there... I should check the new diary entries.")
    sm.consumeItem(MANA_PARTICLES, sm.getQuantityOfItem(MANA_PARTICLES))
    sm.completeQuestNoCheck(TRACES_OF_MANA)
    sm.setQuestEx(CASE_PROGRESS, "15", "1")
    sm.showClearStageExpWindow(CLEAR_EXP)
sm.dispose()
