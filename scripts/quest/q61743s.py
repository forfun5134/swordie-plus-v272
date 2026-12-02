# [Erel Light] The New Head Captain: Levy asks Erel to come back to Helia
execfile("scripts/quest/_dialogue.py")

EREL_LIGHT = 9201711
LEVY = 9201755
SILENT_CRUSADE_SAFE_HOUSE = 931050500
NAMELESS_TOWN = 450001000
KATANOS = 693007001
NEW_HEAD_CAPTAIN = 61743

if sm.getFieldID() == SILENT_CRUSADE_SAFE_HOUSE:
    boxSpeaker(EREL_LIGHT, BOX_CLOSEABLE, 1)
    sm.sendNext("#face0#I don't think I can do that from here.\r\nI should try again from somewhere else.")
else:
    boxSpeaker(LEVY, BOX_CLOSEABLE, 1)
    sm.sendNext("#face0#Erel! It's been awhile.")
    if sm.getFieldID() != NAMELESS_TOWN:
        boxSpeaker(LEVY, BOX_CLOSEABLE, 1)
        if sm.sendAskYesNo("#face0#I'm sorry to ask, but could you come back to Helia for a bit?\r\n\r\n #b(If you accept, you will be moved to Helia immediately.)#k"):
            sm.startQuest(NEW_HEAD_CAPTAIN)
            sm.completeQuestNoRewards(NEW_HEAD_CAPTAIN)
            sm.warp(KATANOS, 0)
sm.dispose()
