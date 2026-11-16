from net.swordie.ms.constants import BossConstants

VON_LEON_NPC = BossConstants.VON_LEON_SUMMON_NPC
VOICE = "Voice.img/vonleon/0"
VOICE_VOLUME = 100
ENTRANCE_FORMS = {
    BossConstants.VON_LEON_EASY_FIELDID: 8840013,
    BossConstants.VON_LEON_NORMAL_FIELDID: 8840010,
    BossConstants.VON_LEON_HARD_FIELDID: 8840018,
}
BOSS_X = 28
BOSS_Y = -181

sm.playExclSoundWithDownBGM(VOICE, VOICE_VOLUME)
sm.removeEscapeButton()
accepted = sm.sendAskAccept2("Are you the warriors who came to defeat me? "
                             "Or are you from the anti-Black Mage Alliance? "
                             "It doesn't matter who you are... There's no need for chitchat. "
                             "I know why you're here...\r\nBring it on, you fools!#k")
form = ENTRANCE_FORMS.get(sm.getFieldID())
if accepted and form is not None and sm.getField().getLifeByTemplateId(VON_LEON_NPC) is not None:
    sm.removeNpc(VON_LEON_NPC)
    sm.spawnMob(form, BOSS_X, BOSS_Y, False)
sm.dispose()
