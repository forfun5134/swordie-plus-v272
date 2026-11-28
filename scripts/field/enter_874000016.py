# Ritual Altar (874000016): Kengo blocks the way to the princess and shows himself as Akechi Mitsuhide, then the
# player duels him. Covers 65534 Oda's Awakening, 65535 Promises and Betrayal and 65536 War's End (its "boss"
# record is the kill); none of their ends name a script.
execfile("scripts/quest/_asura.py")

if sm.hasQuestCompleted(WARS_END) or not (sm.hasQuest(ODAS_AWAKENING) or sm.hasQuestCompleted(ODAS_AWAKENING)):
    sm.warpInstanceOut(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 306  # x -607 to 1106
if not sm.hasQuest(WARS_END):
    scene_open(hide=False)
    objs = scene_npcs((SHINGEN, -470, GROUND, False), (KENSHIN, -390, GROUND, False),
                      (MITSUHIDE, 260, GROUND, True))
    scene_reveal()

    say(MITSUHIDE, "What a bother. I'd hoped I wouldn't have to reveal myself...", True)
    say(MITSUHIDE, "I won't be able to fight with that giant hat getting in my way.")
    me("Wait, that's #bKengo#k?", MITSUHIDE)
    say(SHINGEN, "Kengo? Pah! That's #rAkechi Mitsuhide#k. He was one of the Four Heavenly Kings who once served #rOda Nobunaga#k, but betrayed his master at the original Demon King ritual.")
    say(KENSHIN, "He is a monster, and worse, a disloyal one.")
    me("Why stand in our way after using us and luring us here...?!", MITSUHIDE)
    me("Have you renewed your loyalty to Nobunaga?", MITSUHIDE)
    say(MITSUHIDE, "Haha. That's funny. I'd sooner throw away my blade then side with him again.")
    me("Then step aside! If we don't help the princess...", MITSUHIDE)
    say(MITSUHIDE, "Stand down. You don't intervene in another man's fight.")
    say(MITSUHIDE, "Or, I suppose in this case, a woman's.")
    me("You'd let the princess die?!", MITSUHIDE)
    me("All to what, soften up #rOda Nobunaga#k? So you can finish him yourself?!", MITSUHIDE)
    me("Then I have no choice but to take you down...!", MITSUHIDE)
    say(MITSUHIDE, "I'll gladly fight you, #h0#. I've seen your skills. This should be the first interesting battle I've had in ages.")
    me("Everyone stand aside. I will deal with him!", MITSUHIDE)

    if sm.hasQuest(ODAS_AWAKENING):
        sm.completeQuest(ODAS_AWAKENING)
    for quest in (PROMISES_AND_BETRAYAL,):
        if not sm.hasQuestCompleted(quest):
            sm.startQuestNoCheck(quest)
            sm.completeQuest(quest)
    sm.startQuestNoCheck(WARS_END)
    sm.blind(True, 255, 0, 0, 0, 400)
    sm.sendDelay(600)
    sm.sendNpcController(objs[2], False)  # the generals watch from the west edge
    sm.blind(False, 0, 0, 0, 0, 600)
    sm.lockInGameUI(False, True)

# the duel. A timeout or a death leaves 65536 open; Haruaki at the camp sends the player back (enter_874000050).
DUEL_SECONDS = 10 * 60
sm.createClock(0, 0, DUEL_SECONDS)
sm.warpFieldLaterIfStillIn(DUEL_SECONDS * 1000, SAKUNOS_CAMP)
sm.progressMessageFont(3, 20, 15, 0, "Defeat Akechi Mitsuhide.")
sm.spawnMob(MITSUHIDE_MOB, 300, GROUND, False)  # its own data HP, 150m
sm.waitForMobDeath(MITSUHIDE_MOB)
sm.setQuestEx(WARS_END, "boss", "1")
sm.completeQuest(WARS_END)
sm.warpInstanceOut(RESCUE_SCENE)  # the vortex, the rescue and Niwa Nagahide (enter_874000017)
sm.dispose()
