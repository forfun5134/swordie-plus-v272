from net.swordie.ms.connection.packet import UserPacket
# 37601 [Reverse City] What Washed Up - start: Legato (3003111), Nameless Town
# Official summary: Legato has something to say about an item that washed up on the river; you check the
# walkie-talkie that washed up. The walkie-talkie is checked here, so the quest is finished in the same talk.
SKIP_WORD = "Skip"
SKIP_REWARD = 2630437
SKIP_RECORD = 38501
SKIP_FIELD = 450014050
SKIPPED_QUESTS = [SKIP_RECORD] + range(37601, 37621)

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3003111)
if sm.sendAskYesNo("You can skip all #b#eReverse City#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\nIf you select #b#eYes#n#k, you can #r#eskip#n#k the Reverse City story or watch a #r#estory summary#n#k for the Reverse City region(s).\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\nIf you select #r#eNo#n#k, you will need to play through the quests as normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
    answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through them,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you enter #r#eSkip#n#k, the quests will be #r#einstantly completed#n#k.\r\nIf you enter #r#eView Summary#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, after you skip all of the regional story quests,\r\nyou will not be able to play the\r\n#b#eReverse City region prerequisite quests\r\nas this character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
        sm.giveItem(SKIP_REWARD)
        sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
        sm.createQuestWithQRValue(37600, "01=h0;09=h0;10=h0;11=h0;12=h0;13=h0;14=h0;15=h0;16=h0;17=h0;18=h0;19=h0;20=h0")
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        chr.write(UserPacket.scriptProgressMessage("Reverse City Story Quest Skip Complete"))
        sm.warp(SKIP_FIELD)
        sm.setSpeakerType(3)
        sm.setParam(37)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(9063744)
        sm.sendSay("#face0#You can find #rrecommended hunting zones#k in the #bMaple Guide#k. Put in some time #bhunting#k and rack up those levels!")
    sm.dispose()
sm.setSpeakerID(3003111) # Legato
sm.sendNext("#h0#, something washed up on the river this morning. I've never seen anything like it.")
sm.setPlayerAsSpeaker()
sm.sendSay("(It's a #bwalkie-talkie#k. Battered, but it still works. Static crackles out of it...)")
sm.sendSay("(...Voices come through the noise. Someone is talking about their city being turned #bupside-down#k.)")
sm.setSpeakerID(3003111) # Legato
sm.sendSay("Things drift down the Arcane River from all sorts of places, but a whole city? If it came from upstream, there's an old #bsubway station#k up there.")
sm.startQuest(parentID)
sm.setQRValue(parentID, "dummy", "1")
sm.completeQuestNoCheck(parentID)
sm.sendSay("Talk to me again when you're ready to look into it.")
