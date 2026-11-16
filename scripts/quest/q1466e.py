# 1466 A Greater Power, end
ARCANE_SYMBOL = 1712000
MEMORY_KEEPER = 2140001
MAPLE_GUIDE_5TH_JOB = 102620
MAPLE_GUIDE_ARCANE = 102619
ARCANE_SYMBOL_NOTICE = "You will deal more damage to monsters in the Arcane River \r\nwith the Arcane Symbol equipped."

if not sm.hasQuest(parentID) or not sm.isComplete(parentID):
    sm.dispose()
if not sm.canHold(ARCANE_SYMBOL):
    sm.sendSayOkay("Please make room in your Equip inventory to receive the Arcane Symbol.")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
sm.sendNext("So, how was it facing those monsters?\r\n\r\n#b#L0# They're stronger than expected. I don't think I can take them alone.")
sm.sendNext("Of course... The power of the body and the power of the soul are different. Without #bArcane Power#k, you stand no chance against the threats that lie ahead. And only one tapped into the Erda Flow can wield true #bArcane Power#k")
sm.sendNext("But there is a way. You can forge the Erda within you into the shape of an #bArcane Symbol#k.\r\n\r\n#b#L0# Arcane Symbol?")
sm.sendNext("The #bArcane Symbol#k is a mark of sorts that protects your soul like a totem. Without it, your strength will be sapped within the Erda Flow.")
sm.sendSay("I will give you the most basic symbol for now. It won't be complete at first. But after you gain enough experience there, #bthe symbol will grow more elaborate, and you will be able to enhance its power.#k Don't rush the process... it will happen in time.\r\n#b#i1712000:# #t1712000:# x1#k")
sm.giveItem(ARCANE_SYMBOL)
sm.completeQuest(parentID)
sm.progressMessageFont(ARCANE_SYMBOL_NOTICE)
sm.setQuestEx(MAPLE_GUIDE_ARCANE, "arcane", "6")
sm.setQuestEx(MAPLE_GUIDE_ARCANE, "m3", "1")
sm.setQuestEx(MAPLE_GUIDE_5TH_JOB, "new", "1")
sm.dispose()
