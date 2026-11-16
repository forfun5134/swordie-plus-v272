# 1402 Magicians of Ellinia - Grendel the Really Old (Magic Library), start
GRENDEL = 1032001

sm.setSpeakerID(GRENDEL)
sm.sendNext("You're the one who wants to follow the path of the Magician.")
sm.sendSay("Magicians use their high intelligence to master all manner of spells.\r\nWe can harm our foes from great range, but we have little HP ourselves.")
if sm.sendAskAccept("You have the potential to become a fine Magician.\r\nDo you wish to study this job?"):
    sm.startQuest(parentID)
    sm.sendSayOkay("I shall make you into a Magician.\r\nTalk to me again in a moment.")
sm.dispose()
