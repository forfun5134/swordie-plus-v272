# Portal script talk_350011400.
# Vertical Wire Route doors: the Black Wings pups remark on the locked door, and the boarding record's password step moves on.
# The other doors of the route (pt_talk1, 2, 13, 15) and pt_talk12 show nothing in the logs.
BOARDING = 33151
LEPI = 1540504
GUPI = 1540502
DOLPI = 1540503

if sm.getFieldID() == 350011400:
    if parentID == 7:
        sm.addPopUpSay(LEPI, 1000, "This door leads up. How do we open it?", "")
        sm.setQuestEx(BOARDING, "password", "1")
    elif parentID == 4:
        sm.addPopUpSay(GUPI, 1000, "I think it has a password.", "")
        sm.addPopUpSay(DOLPI, 2000, "Smart door. Can't trust anyone who doesn't know the password.", "")
        sm.setQuestEx(BOARDING, "password", "2")
sm.dispose()
