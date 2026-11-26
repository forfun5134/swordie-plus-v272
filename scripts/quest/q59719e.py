# 59719 [Stellar Detectives] The Price of Knowledge - end: Jett takes the monster loot to the informant. Lines as in
# the GMS playthrough (Jaqdaw, "Stellar Detective 3", 17:37 to 17:40).
execfile("scripts/quest/_stellar.py")

PRICE_OF_KNOWLEDGE = 59719
AWESOME_MONSTER_LOOT = 4034898
CLEAR_EXP = 275400

if sm.hasQuest(PRICE_OF_KNOWLEDGE) and sm.hasItem(AWESOME_MONSTER_LOOT, 30):
    scene(JETT, "Hey, some of this junk is actually pretty cool. Let's see if he's willing to talk.", True)
    scene(CHASE, "Heeeey! Wait, how do we know you're not gonna run out with our, uh... valuable monster-junk?")
    scene(JETT, "I'm hurt that you would even think that. Anyway, I'll contact my informant and see if he's willing to deal.")
    scene(CHASE, "Yeah!")
    sm.consumeItem(AWESOME_MONSTER_LOOT, sm.getQuantityOfItem(AWESOME_MONSTER_LOOT))
    sm.completeQuestNoCheck(PRICE_OF_KNOWLEDGE)
    sm.setQuestEx(CASE_PROGRESS, "20", "1")
    sm.showClearStageExpWindow(CLEAR_EXP)
sm.dispose()
