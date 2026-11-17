# Item Burning Plus window: a stage's button while its missions are still open
MAPLE_ADMINISTRATOR = 9010000
PARAM = 4

# only ItemBurningPlus starts this, with action; started bare it just closes
try:
    action
except NameError:
    action = None

sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if action == "progress":
    sm.sendSayOkay("The mission is still in progress.\r\n\r\nPlease come back after completing all the missions.")
