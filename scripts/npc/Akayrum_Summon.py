from net.swordie.ms.constants import BossConstants

NPC = BossConstants.ARKARIUM_NORMAL_NPC
FORM = BossConstants.ARKARIUM_NORMAL_ENTRANCE_FORM

sm.playExclSoundWithDownBGM(BossConstants.ARKARIUM_QUESTION_VOICE, BossConstants.ARKARIUM_VOICE_VOLUME)
sm.removeEscapeButton()
accepted = sm.sendAskAccept2("I suppose I should thank you for barging in here. If you hadn't gone to the trouble of destroying my life's work,\r\n\r\n#rI would feel a slight pang of guilt at making you suffer.#k")
if accepted and sm.getField().getLifeByTemplateId(NPC) is not None:
    sm.removeNpc(NPC)
    sm.spawnMob(FORM, BossConstants.ARKARIUM_BOSS_X, BossConstants.ARKARIUM_BOSS_Y, False)
sm.dispose()
