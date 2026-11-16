# id 2976 (Beach Bum), Little Richie (1082002)
sm.setSpeakerType(4)
sm.setSpeakerID(1082002)
sm.sendNext("Lucky you, lucky day! I've got something special for you, yes I do!")
if sm.sendAskAccept2("Look at this #b<Beach Bum>#k title I had made for you!\r\nNow everybody will know how many bummers you took away from my beloved Gold Beach."):
    sm.startQuest(parentID)
    sm.completeQuest(parentID)
sm.dispose()
