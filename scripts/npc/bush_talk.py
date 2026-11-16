# Forest (1541028), the bush on the Six Path Crossway scene (993166026). Rondo's Hat (36326): three hats lie in it and
# the player picks Rondo's, then goes back to the Six Path Crossway.
RONDOS_HAT = 36326
OLD_WISCONSIN = 4036848
HATS = (4036849, 4036850, OLD_WISCONSIN)
CLICK = "Map/Obj/guide.img/tutorial/key/8"
SIX_PATH_CROSSWAY = 104020000
ST00 = 1
SELF = 549
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

if sm.hasQuest(RONDOS_HAT) and not sm.hasItem(OLD_WISCONSIN):
    if not sm.canHold(OLD_WISCONSIN):
        sm.chatScript("Make room in your Etc inventory first.")
        sm.dispose()
    menu = " ".join("#L%d##i%d# #t%d##l" % (i, hat, hat) for i, hat in enumerate(HATS))
    sm.setSpeakerType(3)
    sm.setParam(SELF)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    picked = 0
    while picked != OLD_WISCONSIN:
        picked = HATS[sm.sendNext("There are three hats on the ground.\r\nWhich one is Rondo's hat?\r\n" + menu)]
    sm.reservedEffectRepeat(CLICK, False, False, 0, 0, 1)
    sm.giveItem(OLD_WISCONSIN)
    sm.warp(SIX_PATH_CROSSWAY, ST00)
sm.dispose()
