# Forest of Peace : Pitch-Black Forest 2 (302030100), the lost portals
PARAM_17 = 17
ARIN_RECORD = 32628
GUNSHOT_SOUND = "cannonshooter/bang"
SOUND_VOLUME = 100

if sm.getQuestEx(ARIN_RECORD, "bang1") != "1":
    sm.setSpeakerType(3)
    sm.setParam(PARAM_17)
    sm.sendNext("This is awful... I'm completely lost. I really can't find the White Mage.")
    sm.sendSay("...I have no choice. We'll have to go back to the start. This is embarrassing.")
    sm.playSound(GUNSHOT_SOUND, SOUND_VOLUME)
    sm.sendSay("...?! A gunshot?")
    sm.sendSay("(You feel uneasy. Go to where Arin is.)")
    sm.setQuestEx(ARIN_RECORD, "bang1", "1")
sm.dispose()
