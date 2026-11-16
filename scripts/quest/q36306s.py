# 36306 Victoria Island or Bust - Vasily (22000) at Maple Road : Port; the boat scene plays on the Sangri-La
BOAT_BOARDING_TICKET = 4033919
SANGRI_LA = 993166002
OVERRIDE_SPEAKER = 4

if not sm.hasItem(BOAT_BOARDING_TICKET):
    sm.chatScript("You need a Boat Boarding Ticket.")
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(OVERRIDE_SPEAKER)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(22000)
sm.sendNext("All right, your ticket checks out. Welcome aboard.")
sm.consumeItem(BOAT_BOARDING_TICKET, 1)
sm.startQuest(parentID)
sm.warp(SANGRI_LA)
sm.dispose()
