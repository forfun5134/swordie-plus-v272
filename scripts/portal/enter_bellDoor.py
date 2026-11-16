execfile("scripts/quest/_dialogue.py")
SITTING_ROOM_ENTRANCE = 3001023
HELISEUM_HEIGHTS_ENTRY = 401060000

npcSpeaker(SITTING_ROOM_ENTRANCE)
answer = sm.sendSay("Where would you like to go?#b\n#b#L0#Velderoth's Chambers#l#b\n#b#L1#Heliseum Heights Entry#l\n#L2#Cancel#l")

if answer == 0:
    if sm.getParty() is None:
        sm.createSoloParty()

    if not sm.isPartyLeader():
        sm.sendSay("Please have your party leader enter if you wish to face Velderoth.")
    elif sm.checkParty():
        sm.warpInstanceIn(401053100, 0, True)
elif answer == 1:
    sm.warp(HELISEUM_HEIGHTS_ENTRY)
