# Zipangu : Mushroom Shrine (800022002)
TAKENO_KONOKO = 9111001
BOX_FLIP = 57
BOX = 37
TENGU = 9111008
KAMAITACHI = 9111003
TAKENO_KONOKO_S_ADVICE = 58740
QUEST_58792 = 58792
ENTRANCE_TO_GRIEVING_GROTTO = 800022000
ASK_WHO_DO_YOU_WANT = "#face0#Who do you want to take with you? They're both reliable, so there's no wrong choice!\r\n#L0# #bGo with Tengu.#l#k\r\n#L1# #bGo with Kamaitachi.#l#k"
ASK_WHO_DO_YOU_WANT_RIGHT = 0

if sm.hasQuestCompleted(TAKENO_KONOKO_S_ADVICE):
    sm.dispose()
sm.completeQuestNoCheck(TAKENO_KONOKO_S_ADVICE)
sm.setQRValue(58703, "appear")
sm.setQRValue(58708, "appear")
sm.lockInGameUI(True, False)
takeno_konoko = sm.sendNpcController(TAKENO_KONOKO, 1915, -290)
sm.showNpcSpecialActionByObjectId(takeno_konoko, "summon", 0)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(You told Takeno Konoko about what you saw in Grieving Grotto.)")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TAKENO_KONOKO)
sm.sendSay("#face0#I see... So that's why there haven't been any specters nearby...")
sm.sendSay("#face0#I'm worried that all that dark energy gathering at Grieving Grotto might drive the specters berserk. You should investigate that cult and its leader.")
sm.setParam(BOX_FLIP)
sm.sendSay("I can't go alone! But I'm not scared or anything...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TAKENO_KONOKO)
sm.sendSay("#face0#Hmm... I know someone that can help you investigate.")
tengu = sm.sendNpcController(TENGU, 2035, -290)
sm.showNpcSpecialActionByObjectId(tengu, "summon", 0)
kamaitachi = sm.sendNpcController(KAMAITACHI, 1795, -290)
sm.showNpcSpecialActionByObjectId(kamaitachi, "summon", 0)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(3000)
sm.speechBalloonForUser(True, 0, 0, "I am familiar with the dealings of spirits.", 2500, 1, 0, 0, 0, 4, TENGU)
sm.speechBalloonForUser(True, 0, 0, "The first step of any investigation is to examine the evidence!", 2500, 1, 0, 0, 0, 4, KAMAITACHI)
while sm.sendNext(ASK_WHO_DO_YOU_WANT) != ASK_WHO_DO_YOU_WANT_RIGHT:
    pass
sm.setQuestEx(TAKENO_KONOKO_S_ADVICE, "state", "9111008")
sm.setQRValue(QUEST_58792, "tengu")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
sm.sendNext("#face0#......")
sm.showEffect("Effect/OnUserEff.img/emotion/ddam", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1000)
sm.setParam(BOX_FLIP)
sm.sendNext("(Uh... There's no bad choices, right?)")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(TAKENO_KONOKO)
sm.sendSay("#face0#Tengu is a quiet soul, but he's kind! I know you two will get along.")
sm.sendSay("#face0#It's up to you now.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(takeno_konoko, False)
sm.sendNpcController(tengu, False)
sm.sendNpcController(kamaitachi, False)
sm.lockInGameUI(False, True)
sm.warp(ENTRANCE_TO_GRIEVING_GROTTO)
sm.dispose()
