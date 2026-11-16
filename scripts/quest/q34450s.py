# id 34450 ([Arcana] Farewell, City of Nightmares): skip prompt for the Arcana prerequisite quests, else the Quest.wz start
SKIP_WORD = "Skip"
SKIP_REWARD = 1712004
SKIP_RECORD = 38505
SKIP_FIELD = 450005000
SYMBOL_QUEST = 34458
SKIPPED_QUESTS = [SKIP_RECORD] + range(34450, 34479)

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3003422)
if sm.sendAskYesNo("You can skip all #b#eArcana#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\nIf you select #b#eYes#n#k, you can #r#eskip#n#k the Arcana story or watch a #r#estory summary#n#k for the Arcana region(s).\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\nIf you select #r#eNo#n#k, you will need to play through the quests as normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
    answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through the quests,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you select #r#e'Skip'#n#k, the quest will be #r#einstantly completed#n#k.\r\nIf you enter #r#e'View Summary'#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, once all regional story quests have been skipped,\r\nyou will not be able to play the existing\r\n#b#e<Arcana> region prerequisite\r\nquests with the same character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
        sm.giveItem(SKIP_REWARD)
        sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        sm.startRecordQRValue(SYMBOL_QUEST)
        sm.completeQuestNoRewards(34479)
        for questID in (34487, 34488, 34490):
            sm.startQuestNoCheck(questID)
        sm.warp(SKIP_FIELD)
        sm.setSpeakerType(3)
        sm.setParam(37)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(9063744)
        sm.sendSay("#face0#You can find #rrecommended hunting zones#k in the #bMaple Guide#k. Put in some time #bhunting#k and rack up those levels!")
    sm.dispose()
sm.questStartDialogue(parentID)
