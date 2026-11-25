# Operation Ultima (Event List 4/5, Shadow Supplies): participating turns the event on for this character. The gauge,
# the Shadowdealers' Box and the 10-a-day activation budget are not modelled yet; the skill itself comes with the
# event's own field buff and is not granted here.
from net.swordie.ms.client.character.ultima import UltimaEvent

if not sm.hasQuest(600553) and not sm.hasQuestCompleted(600553):
    sm.startQuestNoCheck(600553)
    chr.chatMessage("Shadow Supplies is active. Defeat 500 enemies near your level to summon a Shadowdealers' Box.")
else:
    chr.chatMessage("Shadow Supplies is already active.")
