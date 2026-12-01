# Item Burning Plus (Event List, 8-stage run): starts the join dialog from the Event List, or opens the window
MAPLE_ADMINISTRATOR = 9010000
PARAM = 4

sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.hasItemBurningWindow():
    sm.openItemBurningWindow()
elif not sm.canJoinItemBurning():
    why = sm.itemBurningJoinRefusal()
    if why:
        sm.sendSayOkay(why)
elif sm.sendAskYesNo("Take part in #bItem Burning Plus#k with this character? One character of your login can take part in each event."):
    why = sm.joinItemBurning()
    if why:
        sm.sendSayOkay(why)
    else:
        sm.sendSayOkay("Open the #bItem Burning Box#k in your Use tab to get your Challenger equipment.")
sm.dispose()
