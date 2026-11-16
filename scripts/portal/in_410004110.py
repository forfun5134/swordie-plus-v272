# Vallora (410004100) in01: the ship's guard lets only a crew member board, so the Flora Soldier Hat has to be on
FLORA_SOLDIER = 3006677
REN = 3006670
FLORA_SOLDIER_HAT = 1006861
BELOW_DECK_410004110 = 410004110
VALLORA_410004100 = 410004100
FROM_VALLORA_PORTAL = 4
DEST = {
    (VALLORA_410004100, FROM_VALLORA_PORTAL): (BELOW_DECK_410004110, 1),
}

dest = DEST.get((sm.getFieldID(), parentID))
if dest is not None:
    if sm.isEquipped(FLORA_SOLDIER_HAT):
        sm.warp(dest[0], dest[1])
    else:
        sm.setSpeakerType(3)
        sm.setParam(37)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(FLORA_SOLDIER)
        sm.sendNext("#face0#Stop right there! One more step, and I'll arrest you for trespassing on a High Flora naval vessel!")
        sm.setInnerOverrideSpeakerTemplateID(REN)
        sm.sendSay("#face0##fc0xFFbfbfbf#(I forgot my disguise...)\r\n\r\n#r(* Please equip the Flora Soldier Hat and try again.)")
sm.dispose()
