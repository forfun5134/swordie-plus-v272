# 36326 Rondo's Hat - start (from the quest list, after 36325). Accepting moves the player to the Six Path Crossway
# scene (993166026, the copy that holds the bush, Forest 1541028), where the hat is in the bush (npc/bush_talk.py).
SIX_PATH_CROSSWAY_SCENE = 993166026

sm.setPlayerAsSpeaker()
if not sm.sendAskAccept("#b(Shall we go to the #m104020000#, as Camila suggested?)#k\r\n\r\n"
                        "#b(* If you accept you'll be moved to the Six Path Crossway.)"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(SIX_PATH_CROSSWAY_SCENE)
sm.dispose()
