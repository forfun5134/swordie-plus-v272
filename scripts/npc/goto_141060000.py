# Helmsman Tanya (1510006) | All over Riena Strait
HELMSMAN_TANYA = 1510006
PORTAL_IN_STRAIT = {
    141000000: 1,  # Glacial Observatory
    141010000: 2,  # Ice Station 1
    141010400: 7,  # Nora's Cove
    141020000: 3,  # Ice Station 2
    141040000: 5,  # Barbara's House
    141030000: 4,  # Ice Station 3
    141050000: 6,  # Glacier Cutter Base
}

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(HELMSMAN_TANYA)
if sm.sendAskYesNo("Mate, are you ready to depart?"):
    portal = PORTAL_IN_STRAIT.get(sm.getFieldID())
    if portal is not None:
        sm.warp(141060000, portal)
sm.dispose()
