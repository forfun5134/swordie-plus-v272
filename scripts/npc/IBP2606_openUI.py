# Item Burning Plus (Event List, Challenger World group): its window with every stage's gear
from net.swordie.ms.client.character.challenger import ItemBurningPlus

# the same speaker context the Participate script uses; the client honours OPEN_UI only inside it
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(9010000)
ItemBurningPlus.open(chr)
