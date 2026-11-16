# [Elodin] Ask the Fairies 1 (37153): Arwen the Fairy
ARWEN = 1032100
NPC_BOX = 4
PLAYER_BOX = 2

sm.setSpeakerID(ARWEN)
sm.setParam(NPC_BOX)
sm.setInnerOverrideSpeakerTemplateID(ARWEN)
sm.sendNext("Why the South Forest? You really shouldn't stick your nose where it doesn't belong.")
sm.setParam(PLAYER_BOX)
sm.sendSay("But I...")
sm.setParam(NPC_BOX)
sm.setInnerOverrideSpeakerTemplateID(ARWEN)
sm.sendSay("I don't want to talk about that any more.")
sm.setParam(PLAYER_BOX)
sm.sendSay("(If anything, Arwen's even less interested than Wing. Maybe Rowen...)")
sm.dispose()
