# [Elodin] Ask the Fairies 1 (37153): Wing the Fairy
WING = 1032106
NPC_BOX = 4
PLAYER_BOX = 2

sm.setSpeakerID(WING)
sm.setParam(NPC_BOX)
sm.setInnerOverrideSpeakerTemplateID(WING)
sm.sendNext("I've never thought about visiting the South Forest. Not very interesting if you ask me. Are you sure you want to go there?")
sm.setParam(PLAYER_BOX)
sm.sendSay("(Wing's disinterest is clear. But you might convince Arwen to go.)")
sm.dispose()
