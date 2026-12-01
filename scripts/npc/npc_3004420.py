# Magne, Cernium Square.
ROUTES = (410001050, 410001054, 410001058)

if sm.getFieldID() == 410000500 and sm.hasQuest(39946):
    sm.setSpeakerID(3004420)
    menu = "#b" + "\r\n".join("#L%d##m%d##l" % (index, field) for index, field in enumerate(ROUTES))
    route = sm.sendNext(menu)
    if 0 <= route < len(ROUTES):
        sm.warpInstanceIn(ROUTES[route], 0)
