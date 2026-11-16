# 32144 [Theme Dungeon] Ellinel Fairy Academy (Eckhart, start)
ECKHART = 1101006
QUEST_ALERT = 1099
ELLINEL_FAIRY_ACADEMY_ENTRY = 32148
NORTH_FOREST_GIANT_TREE = 101030000

sm.setSpeakerType(4)
sm.setSpeakerID(ECKHART)
if sm.sendAskAccept2("Ah, you couldn't have come at a better time. I've received some disturbing news... \r\n\r\n#b(The #rEllinel Fairy Academy#b is a special theme dungeon. It has a max level of #rLv. 59#b, with enemies suited to your level."):
    sm.sendNext("There's been an incident at the #bEllinel Fairy Academy#k. Unlike Ellinia, Ellinel has been a sacred place for fairies to live and learn uninterrupted by the outside world. However, a #rhuman Magician#k has trespassed on their territory.")
    sm.sendSay("I don't know all the details, but I know our relationship with the fairies is strained enough as it is. Will you go to the North Forest near Ellinia and meet with #bFanzy#k?")
    if not sm.sendAskYesNo("If you'd rather, I can send you directly to Fanzy. It might save you a search."):
        sm.dispose()
    sm.sendNext("Good choice. I'll send you right to him.")
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.setQRValue(ELLINEL_FAIRY_ACADEMY_ENTRY, "")
    sm.warp(NORTH_FOREST_GIANT_TREE)
sm.dispose()
