# Tengu (9113002): the start of the Trial of the Crow
TENGU = 9113002
PARAM_2 = 2
START = "start"

if sm.fieldHasProperty(START):
    sm.dispose()
sm.setSpeakerType(4)
sm.setSpeakerID(TENGU)
sm.setParam(PARAM_2)
if sm.sendAskYesNo("Will you start the trial?"):
    sm.setFieldProperty(START, True)
sm.dispose()
