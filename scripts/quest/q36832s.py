# 36832 [Ren] For What Ails You - start
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(I can't wait. I need to go buy the elixir.)"):
    sm.dispose()
sm.startQuest(parentID)
sm.dispose()
