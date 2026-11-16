sm.setSpeakerType(8)
sm.setParam(2)
if sm.sendAskYesNo("I've got all the elixir. Time to return to Gardin."):
    sm.warp(262010000, 3)
sm.dispose()
