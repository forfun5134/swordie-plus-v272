# Operation Ultima (Event List 4/6, Specter Blast): a two-player mini-game in the Mental Realm. Its fields, waves and
# weekly EXP are not modelled yet, so participating says so instead of doing nothing.
from net.swordie.ms.client.character.ultima import UltimaEvent

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(9010000)
sm.sendSayOkay("Specter Blast is a two-player mini-game in the Mental Realm.\r\n\r\n"
               "It is not available on this server yet.")
