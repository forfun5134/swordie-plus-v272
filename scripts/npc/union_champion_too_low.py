# The Legion window's Champion register button for a character below the champion level: Sir Hamselot says no
from net.swordie.ms.client.character.union import ChampionModule
from net.swordie.ms.client.character.union import ChampionRaid

sm.setSpeakerType(3)
sm.setSpeakerID(0)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(ChampionRaid.HAMSELOT)
sm.sendSayOkay(ChampionModule.TOO_LOW)
sm.dispose()
