# [6th Job] Merged Dimension: the quest the client offers on its own at level 260 starts the questline
execfile("scripts/quest/_dialogue.py")
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ

LILY = 3006351
ELWIN = 3006352

if SJ.eligible(chr):
    for who, text in [(LILY, "It was all true..."),
                      (LILY, "Maple World and Grandis are one now!"),
                      (ELWIN, "Ugh, I'm shaking..."),
                      (LILY, "It's not you. This whole place is shaking!")]:
        boxSpeaker(who, 4)
        if text.startswith("It was"):
            sm.sendNext(text)
        else:
            sm.sendSay(text)
    boxSpeaker(LILY, 4)
    if sm.sendAskYesNo("#h0#! Are you okay? Come on!\r\n\r\n#r(* If you accept, you will move to the Barrier Between Worlds.)#k"):
        SJ.enter(chr)
sm.dispose()
