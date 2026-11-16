# 32663 [Grand Athenaeum] White Mage Minion - end
PARAM_4 = 4
LIBRARIAN = 2500002
FOOD_FOR_THE_SOUL = 32666
GRAND_ATHENAEUM = 302001000

sm.setSpeakerType(4)
sm.setSpeakerID(LIBRARIAN)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(LIBRARIAN)
sm.sendNext("How was #eEpisode I: The White Mage#n? It's pretty fun walking around in someone else's shoes for a bit, isn't it? Time to head back to reality.")
if sm.tryCompleteQuest(parentID):
    sm.setQuestEx(FOOD_FOR_THE_SOUL, "ch1", "1")
    sm.sendPrev("Do you want to try any other books? I'll give you a gift for reading everything!")
    sm.warp(GRAND_ATHENAEUM)
sm.dispose()
