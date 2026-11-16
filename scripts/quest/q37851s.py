# 37851 [Esfera] The Strangers (start)
SKIP_WORD = "Skip"
SKIP_REWARD = 2438411
SKIP_RECORD = 38507
SKIP_FIELD = 450007040
SYMBOL_QUEST = 34590
SKIPPED_QUESTS = [SKIP_RECORD] + range(37851, 37872)

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3003500)
if sm.sendAskYesNo("You can skip all #b#eEsfera#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\n* If you select #b#e'Yes'#n#k, you can #r#eskip#n#k the Esfera story or\r\nwatch a #r#estory summary#n#k.\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\n* If you select #r#e'No'#n#k, you will need to play through the quests\r\nas normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
    answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through the quests,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you select #r#e'Skip'#n#k, the quest will be #r#einstantly completed#n#k.\r\nIf you enter #r#e'View Summary'#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, once all regional story quests have been skipped,\r\nyou will not be able to play the existing\r\n#b#e<Esfera> region prerequisite\r\nquests with the same character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
        sm.giveItem(SKIP_REWARD)
        sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        sm.startRecordQRValue(SYMBOL_QUEST)
        sm.startQuestNoCheck(34593)
        sm.addQRValue(34560, "30=h1;31=h1;32=h0;33=h1;38=h1")
        sm.addQRValue(37900, "41=h0")
        sm.warp(SKIP_FIELD)
        sm.setSpeakerType(3)
        sm.setParam(37)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(9063744)
        sm.sendSay("#face0#You can find #rrecommended hunting zones#k in the #bMaple Guide#k. Put in some time #bhunting#k and rack up those levels!")
    sm.dispose()
JEAN = 3003406

sm.setSpeakerID(JEAN)
sm.setBoxChat()
sm.sendNext("#face0##h0#! We've got a problem! Where are you? You need to get to Trueffet Square right now.")
sm.setBoxChat()
sm.flipBoxChat()
sm.flipBoxChatPlayerAsSpeaker()
sm.sendNext("What's going on?")
sm.setSpeakerID(JEAN)
sm.setBoxChat()
sm.sendNext("#face0#Some suspicious folks have been seen poking around Morass.")
sm.sendNext("#face0#I think they're looking for signs that the Erda has been disturbed. Disturbed by outsiders like you, I mean.")
sm.sendNext("#face0#They may not be dangerous, but you should talk to them before they cause trouble. I can't leave Trueffet right now, I'm not feeling stable.")
if sm.sendAskYesNo("#face0#At this rate they'll reach Trueffet soon. Please hurry.\r\n#b(If you accept, you will be moved to Abandoned Area 4.)#k"):
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
    sm.createQuestWithQRValue(34560, "40=h1;77=h1;78=h1")
    sm.warp(450006330)
else:
    sm.sendNext("#face0#Talk to me when you're ready.")
