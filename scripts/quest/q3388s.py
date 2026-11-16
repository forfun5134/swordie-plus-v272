# 3388 [Magatia] The Truth of Magatia
PARAM_2 = 2
EREVE = 130000000

sm.setSpeakerType(3)
sm.setParam(PARAM_2)
sm.sendNext("I delivered Dr. De Lang's notes to Phyllia and revealed the truth. Now that we've discovered signs of the Black Mage in such an unexpected place, we must inform the Alliance.")
if sm.sendAskAccept2("Shall we head to Ereve?\r\n\r\n#b#e(If you accept, you'll travel there immediately.)#n#k"):
    sm.startQuest(parentID)
    sm.warp(EREVE)
sm.dispose()
