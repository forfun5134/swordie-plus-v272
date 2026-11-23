# @friendship: the character's linked Friendship and Couple Rings, and unlinking one of them.
# Contributed by sn00py (from the Discord).
from net.swordie.ms.client.friend import FriendshipManagement

chr = sm.getChr()
pairs = FriendshipManagement.pairIds(chr)
if len(pairs) == 0:
    sm.sendSayOkay("You don't have any linked rings.")
else:
    selected = 0
    if len(pairs) > 1:
        options = "Which ring would you like to manage?\r\n"
        for i in range(len(pairs)):
            options += "\r\n#L" + str(i) + "#" + FriendshipManagement.label(chr, pairs[i]) + "#l"
        selected = sm.sendNext(options)
    details = FriendshipManagement.details(chr, pairs[selected])
    if details is None:
        sm.sendSayOkay("That ring is no longer linked.")
    elif sm.sendNext(details + "\r\n\r\n#L0##rUnlink these rings#k#l\r\n#L1#Never mind#l") == 0:
        if sm.sendAskYesNo("Unlinking removes #rboth rings#k, yours and your partner's, even if they're offline. "
                           "There's no NX refund.\r\n\r\nUnlink them?"):
            sm.sendSayOkay(FriendshipManagement.unlink(chr, pairs[selected]))
sm.dispose()
