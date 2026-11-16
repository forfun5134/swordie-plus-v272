# id 34249 ([Morass] The Flow), field 993017200
SKIP_WORD = "Skip"
SKIP_REWARD = 1712005
SKIP_RECORD = 38506
SKIP_FIELD = 450006130
SYMBOL_QUEST = 34270
FLYING_FISH_LANDING = 450005400
SKIPPED_QUESTS = [SKIP_RECORD] + range(34249, 34273)

if sm.getFieldID() != FLYING_FISH_LANDING:
    sm.setSpeakerType(3)
    sm.setParam(4)
    sm.setInnerOverrideSpeakerTemplateID(3003422)
    if sm.sendAskYesNo("You can skip all #b#eMorass#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\n* If you select #b#e'Yes'#n#k, you can #r#eskip#n#k the Morass story or\r\nwatch a #r#estory summary#n#k.\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\n* If you select #r#e'No'#n#k, you will need to play through the quests\r\nas normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
        answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through the quests,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you select #r#e'Skip'#n#k, the quest will be #r#einstantly completed#n#k.\r\nIf you enter #r#e'View Summary'#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, once all regional story quests have been skipped,\r\nyou will not be able to play the existing\r\n#b#e<Morass> region prerequisite\r\nquests with the same character.#n#k", "", 0, 10)
        if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
            sm.giveItem(SKIP_REWARD)
            sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
            for questID in SKIPPED_QUESTS:
                sm.completeQuestNoRewards(questID)
            sm.startRecordQRValue(SYMBOL_QUEST)
            sm.createQuestWithQRValue(34271, "20=h0;21=h0;30=h0;31=h0;32=h1;33=h0;34=h0;18=h0;35=h0;36=h0;29=h0")
            sm.createQuestWithQRValue(34245, "69=h1")
            sm.startRecordQRValue(34299)
            sm.warp(SKIP_FIELD)
            sm.setSpeakerType(3)
            sm.setParam(37)
            sm.setColor(1)
            sm.setInnerOverrideSpeakerTemplateID(9063744)
            sm.sendSay("#face0#You can find #rrecommended hunting zones#k in the #bMaple Guide#k. Put in some time #bhunting#k and rack up those levels!")
        sm.dispose()
if sm.getFieldID() == 993017200:
    sm.setSpeakerType(3)
    sm.setParam(36)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(3003409) # Flying Fish
    sm.sendNext("#face0#Bloop!")
    sm.setParam(56)
    sm.sendSay("Ah! That sound! That wonderful bubbly sound!")
    sm.setSpeakerType(4)
    sm.setSpeakerID(3003422) # Flying Fish
    res = sm.sendAskAccept("It can only mean one thing! The Flying Fish is back! Time to hurry over to #m450005400#!\r\n#b(If you accept, you'll travel there automatically.)")
    sm.warp(450005400)
elif sm.getFieldID() == 450005400:
    sm.setSpeakerType(3)
    sm.setParam(56)
    sm.setColor(1)
    sm.sendNext("Flying Fish! You're back!")
    sm.setParam(36)
    sm.setInnerOverrideSpeakerTemplateID(3003409) # Flying Fish
    sm.sendSay("#face0#Bloop!")
    sm.setParam(56)
    sm.sendSay("We did it! The forest is rebalanced, and the Arcane River's flow is back to normal! ")
    sm.setSpeakerType(4)
    sm.setSpeakerID(3003422) # Flying Fish
    res = sm.sendAskAccept("Time to Ride the Flying Fish to the next area!\r\n#b(You will move automatically when you accept.)")
    sm.startQuest(parentID)
    sm.completeQuestNoCheck(parentID)
    sm.warp(940204000)

