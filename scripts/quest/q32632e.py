# 32632 [Grand Athenaeum] The Fairy Queen - end
EPHENIA = 2510002

sm.setSpeakerType(4)
sm.setSpeakerID(EPHENIA)
if sm.sendNext("What do YOU want? Come to peddle your inferior human wares? Because YOU have NOTHING that I want.\r\n\r\n#L0##b(Talk about the dark monsters.)#k#l") != 0:
    sm.dispose()
if sm.sendNext("Dark monsters? What of them? They're hardly as vile as you humans, what with your stealing and kidnapping.\r\n\r\n#L0##b(Talk about the White Mage.)#k#l") != 0:
    sm.dispose()
sm.setParam(1)
sm.sendNext("#b(Ephenia's look softens a bit when she hears the name.)#k\r\n\r\nWhite Mage...? W-what business do you have with the White Mage?")
sm.sendSay("He was the one good human that I met in my life. I liked to watch him study magic... He was an idealist, and his passion was incomparable. I know he will make the world a much better place.")
if sm.tryCompleteQuest(parentID):
    sm.setParam(0)
    sm.sendPrev("But...I can't just tell you where he is. I don't even know who you are.")
sm.dispose()
