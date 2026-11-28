# The Legion window's Champion Battleground button when the character can't go in: Sir Hamselot says why
from net.swordie.ms.client.character.union import ChampionRaid

block = ChampionRaid.getEntryBlock(chr)
if block is not None:
    sm.setSpeakerType(3)
    sm.setSpeakerID(0)
    sm.setParam(4)
    sm.setInnerOverrideSpeakerTemplateID(ChampionRaid.HAMSELOT)
    sm.sendSayOkay(block)
sm.dispose()
