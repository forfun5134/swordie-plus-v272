# Portal to leave Ellinel Fairy Academy
FANZY = 1500010
MIDSUMMER_NIGHTS_FOREST_PATH_FROM_ELLINEL = 101074001

sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.setInnerOverrideSpeakerTemplateID(FANZY)
response = sm.sendAskYesNo("Head back to #bNorth Forest: Giant Tree#k?")
if response:
    sm.warp(MIDSUMMER_NIGHTS_FOREST_PATH_FROM_ELLINEL)
