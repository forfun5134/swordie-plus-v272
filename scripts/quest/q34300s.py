# id 34300 ([Lachelein] Festival of Dreams), field 450003000
SKIP_WORD = "Skip"
SKIP_REWARD = 2436037
SKIP_RECORD = 38504
SKIP_FIELD = 450003000
SKIPPED_QUESTS = [SKIP_RECORD] + range(34300, 34333)

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3003201)
if sm.sendAskYesNo("You can skip all #b#eLachelein#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\nIf you select #b#eYes#n#k, you can #r#eskip#n#k the Lachelein story or watch a #r#estory summary#n#k for the Lachelein region(s).\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\nIf you select #r#eNo#n#k, you will need to play through the quests as normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
    answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through them,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you enter #r#eSkip#n#k, the quests will be #r#einstantly completed#n#k.\r\nIf you enter #r#eView Summary#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, after you skip all of the regional story quests,\r\nyou will not be able to play the\r\n#b#eLachelein region prerequisite quests\r\nas this character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
        sm.giveItem(SKIP_REWARD)
        sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        sm.startRecordQRValue(34343)
        sm.warp(SKIP_FIELD)
        sm.setSpeakerType(3)
        sm.setParam(37)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(9063744)
        sm.sendSay("#face0#You can find #rrecommended hunting zones#k in the #bMaple Guide#k. Put in some time #bhunting#k and rack up those levels!")
    sm.dispose()
sm.startQuest(parentID)
sm.setSpeakerType(3)
sm.setParam(2)
sm.sendSayOkay("There are humans in the Arcane River? I should talk to them.")
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3003225) # Rabbit Mask
sm.sendNext("I'm happy, HAPPY I tell you!")
sm.createQuestWithQRValue(parentID, "NpcSpeech=30032251")
sm.setInnerOverrideSpeakerTemplateID(3003226) # Cat Mask
sm.sendNext("Fireworks, dancing, the sound of rushing water... I'm so excited!")
sm.createQuestWithQRValue(parentID, "NpcSpeech=30032251/30032262")
sm.setInnerOverrideSpeakerTemplateID(3003227) # Flutist Mask
sm.sendNext("Ha ha ha. Come, celebrate with me!")
sm.setParam(2)
sm.sendSay("This place is strange... Why is everyone wearing masks?")
sm.createQuestWithQRValue(parentID, "NpcSpeech=30032251/30032262/30032273")
